
import os
import uuid
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone
from threading import Event, Lock

import pytest
from dotenv import load_dotenv
from fastapi.testclient import TestClient
from sqlalchemy import create_engine, event, inspect, text
from sqlalchemy.engine import URL
from sqlalchemy.orm import sessionmaker

import main
from main import app
from app.database import get_db
from app.models import ParentUser, ChildProfile
from app.security import hash_pairing_code


@pytest.fixture
def mysql_pairing_test_environment():
    load_dotenv()

    url = URL.create(
        drivername="mysql+pymysql",
        username=os.getenv("DB_USER"),
        password=os.getenv("DB_PASSWORD"),
        host=os.getenv("DB_HOST"),
        port=int(os.getenv("DB_PORT", "3307")),
        database="safenetix_test_db",
    )

    engine = create_engine(
        url,
        pool_pre_ping=True,
        pool_size=5,
        max_overflow=5,
    )

    required_tables = {"parents", "child_profiles"}
    existing_tables = set(inspect(engine).get_table_names())

    if not required_tables.issubset(existing_tables):
        engine.dispose()
        pytest.fail("Required tables are missing from safenetix_test_db.")

    TestingSessionLocal = sessionmaker(
        autocommit=False,
        autoflush=False,
        bind=engine,
    )

    test_email = f"pairing-test-{uuid.uuid4().hex}@test.local"
    pairing_code = "12345678"

    db = TestingSessionLocal()

    try:
        parent = ParentUser(
            full_name="Pairing Concurrency Test Parent",
            email=test_email,
            hashed_password="test-only-hash",
            consent_accepted=True,
        )

        db.add(parent)
        db.flush()

        child = ChildProfile(
            parent_id=parent.id,
            child_name="Pairing Concurrency Test Child",
            platform="roblox",
            pairing_code_hash=hash_pairing_code(pairing_code),
            pairing_code_expires_at=datetime.now(timezone.utc).replace(tzinfo=None) + timedelta(minutes=10),
        )

        db.add(child)
        db.commit()

        parent_id = parent.id
        child_id = child.id

    finally:
        db.close()

    previous_overrides = app.dependency_overrides.copy()

    def override_get_db():
        session = TestingSessionLocal()
        try:
            yield session
        finally:
            session.close()

    app.dependency_overrides[get_db] = override_get_db

    try:
        yield {
            "engine": engine,
            "session_factory": TestingSessionLocal,
            "parent_id": parent_id,
            "child_id": child_id,
            "pairing_code": pairing_code,
        }

    finally:
        app.dependency_overrides.clear()
        app.dependency_overrides.update(previous_overrides)

        cleanup_db = TestingSessionLocal()

        try:
            cleanup_child = cleanup_db.get(ChildProfile, child_id)

            if cleanup_child is not None:
                cleanup_db.delete(cleanup_child)

            cleanup_parent = cleanup_db.get(ParentUser, parent_id)

            if cleanup_parent is not None:
                cleanup_db.delete(cleanup_parent)

            cleanup_db.commit()

        finally:
            cleanup_db.close()
            engine.dispose()


def test_two_devices_cannot_pair_to_same_child_concurrently(
    mysql_pairing_test_environment,
    monkeypatch,
):
    test_data = mysql_pairing_test_environment

    engine = test_data["engine"]
    child_id = test_data["child_id"]
    pairing_code = test_data["pairing_code"]

    first_request_reached_token_generation = Event()
    second_request_started_lock_query = Event()
    release_first_request = Event()

    query_lock = Lock()
    lock_query_count = 0

    original_generate_device_token = main.generate_device_token

    def controlled_token_generation():
        first_request_reached_token_generation.set()

        if not release_first_request.wait(timeout=15):
            raise TimeoutError("Concurrency test synchronization timed out.")

        return original_generate_device_token()

    monkeypatch.setattr(
        main,
        "generate_device_token",
        controlled_token_generation,
    )

    def observe_lock_queries(
        connection,
        cursor,
        statement,
        parameters,
        context,
        executemany,
    ):
        nonlocal lock_query_count

        if "FOR UPDATE" in statement.upper():
            with query_lock:
                lock_query_count += 1

                if lock_query_count == 2:
                    second_request_started_lock_query.set()

    event.listen(engine, "before_cursor_execute", observe_lock_queries)

    device_ids = [
        str(uuid.uuid4()),
        str(uuid.uuid4()),
    ]

    def send_pairing_request(device_id):
        with TestClient(app) as client:
            return client.post(
                "/api/devices/pair/",
                json={
                    "child_id": child_id,
                    "pairing_code": pairing_code,
                    "device_id": device_id,
                },
            )

    try:
        with ThreadPoolExecutor(max_workers=2) as executor:
            first_future = executor.submit(
                send_pairing_request,
                device_ids[0],
            )

            assert first_request_reached_token_generation.wait(
                timeout=10
            ), "First request did not reach token generation."

            second_future = executor.submit(
                send_pairing_request,
                device_ids[1],
            )

            assert second_request_started_lock_query.wait(
                timeout=10
            ), "Second request did not execute its row-lock query."

            release_first_request.set()

            responses = [
                first_future.result(timeout=15),
                second_future.result(timeout=15),
            ]

    finally:
        release_first_request.set()
        event.remove(engine, "before_cursor_execute", observe_lock_queries)

    assert sorted(
        response.status_code for response in responses
    ) == [200, 409]

    successful_response = next(
        response for response in responses
        if response.status_code == 200
    )

    rejected_response = next(
        response for response in responses
        if response.status_code == 409
    )

    assert successful_response.json()["status"] == "success"

    assert rejected_response.json()["detail"] == (
        "A device is already linked. "
        "Unlink it before pairing another device."
    )

    db = test_data["session_factory"]()

    try:
        child = db.get(ChildProfile, child_id)

        assert child is not None
        assert child.device_id in device_ids

        assert child.device_token_hash is not None
        assert child.pairing_code_hash is None
        assert child.pairing_code_expires_at is None
        assert child.pairing_code_attempts == 0

        assert successful_response.json()["device_id"] == child.device_id

    finally:
        db.close()
