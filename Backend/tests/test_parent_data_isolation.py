from datetime import datetime, timezone

import pytest
from fastapi.testclient import TestClient
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker
from sqlalchemy.pool import StaticPool

from main import app
from app.database import Base, get_db
from app.security import get_current_parent
from app.models import (
    ParentUser,
    ChildProfile,
    CommunicationRecord,
    RiskResult,
    Alert,
)


@pytest.fixture
def alert_test_client():
    engine = create_engine(
        "sqlite://",
        connect_args={"check_same_thread": False},
        poolclass=StaticPool,
    )

    Base.metadata.create_all(bind=engine)

    TestingSessionLocal = sessionmaker(
        autocommit=False,
        autoflush=False,
        bind=engine,
    )

    db = TestingSessionLocal()

    parent_a = ParentUser(
        full_name="Parent A",
        email="parent-a@test.local",
        hashed_password="test-hash-a",
        consent_accepted=True,
    )

    parent_b = ParentUser(
        full_name="Parent B",
        email="parent-b@test.local",
        hashed_password="test-hash-b",
        consent_accepted=True,
    )

    db.add_all([parent_a, parent_b])
    db.flush()

    child_a = ChildProfile(
        parent_id=parent_a.id,
        child_name="Child A",
        platform="roblox",
    )

    child_b = ChildProfile(
        parent_id=parent_b.id,
        child_name="Child B",
        platform="roblox",
    )

    db.add_all([child_a, child_b])
    db.flush()

    now = datetime.now(timezone.utc)

    communication_a = CommunicationRecord(
        child_id=child_a.id,
        sender="Stranger",
        message_content="Suspicious message for Child A",
        platform="roblox",
        modality="text",
        conversation_id="conversation-a",
        captured_at=now,
    )

    communication_b = CommunicationRecord(
        child_id=child_b.id,
        sender="Stranger",
        message_content="Suspicious message for Child B",
        platform="roblox",
        modality="text",
        conversation_id="conversation-b",
        captured_at=now,
    )

    db.add_all([communication_a, communication_b])
    db.flush()

    risk_a = RiskResult(
        record_id=communication_a.id,
        risk_score=85,
        risk_category="High",
        explanation="Test risk for Parent A",
        detected_indicators=["Test indicator A"],
        analyzed_at=now,
    )

    risk_b = RiskResult(
        record_id=communication_b.id,
        risk_score=90,
        risk_category="High",
        explanation="Test risk for Parent B",
        detected_indicators=["Test indicator B"],
        analyzed_at=now,
    )

    db.add_all([risk_a, risk_b])
    db.flush()

    alert_a = Alert(risk_result_id=risk_a.id)
    alert_b = Alert(risk_result_id=risk_b.id)

    db.add_all([alert_a, alert_b])
    db.commit()

    def override_get_db():
        yield db

    def override_get_current_parent():
        return parent_a
    previous_overrides = app.dependency_overrides.copy()
    app.dependency_overrides[get_db] = override_get_db
    app.dependency_overrides[get_current_parent] = override_get_current_parent

    client = TestClient(app)

    yield {
        "client": client,
        "parent_a": parent_a,
        "parent_b": parent_b,
        "alert_a": alert_a,
        "alert_b": alert_b,
                "child_a": child_a,
        "child_b": child_b,
        "communication_a": communication_a,
        "communication_b": communication_b,
    }

    app.dependency_overrides.clear()
    app.dependency_overrides.update(previous_overrides)
    db.close()
    engine.dispose()


def test_parent_can_only_see_own_alerts(alert_test_client):
    client = alert_test_client["client"]
    own_alert = alert_test_client["alert_a"]
    other_alert = alert_test_client["alert_b"]

    response = client.get("/api/alerts/")

    assert response.status_code == 200

    alert_ids = [item["id"] for item in response.json()]

    assert own_alert.id in alert_ids
    assert other_alert.id not in alert_ids


def test_parent_cannot_access_another_parents_alert(alert_test_client):
    client = alert_test_client["client"]
    other_alert = alert_test_client["alert_b"]

    response = client.get(f"/api/alerts/{other_alert.id}/")

    assert response.status_code == 404
    assert response.json()["detail"] == "Alert not found."


def test_parent_can_access_own_alert_details(alert_test_client):
    client = alert_test_client["client"]
    own_alert = alert_test_client["alert_a"]

    response = client.get(f"/api/alerts/{own_alert.id}/")

    assert response.status_code == 200
    assert response.json()["id"] == own_alert.id
    assert response.json()["child_name"] == "Child A"
    assert len(response.json()["context"]) == 1
def test_parent_can_only_see_own_children(alert_test_client):
    client = alert_test_client["client"]
    child_a = alert_test_client["child_a"]
    child_b = alert_test_client["child_b"]

    response = client.get("/api/children/")

    assert response.status_code == 200

    child_ids = [item["id"] for item in response.json()]

    assert child_a.id in child_ids
    assert child_b.id not in child_ids


def test_parent_cannot_access_another_parents_child(alert_test_client):
    client = alert_test_client["client"]
    child_b = alert_test_client["child_b"]

    response = client.get(f"/api/children/{child_b.id}/")

    assert response.status_code == 404
    assert response.json()["detail"] == "Child profile not found."


def test_parent_can_access_own_child_communications(alert_test_client):
    client = alert_test_client["client"]
    child_a = alert_test_client["child_a"]
    communication_a = alert_test_client["communication_a"]

    response = client.get(
        f"/api/children/{child_a.id}/communications/"
    )

    assert response.status_code == 200

    communication_ids = [item["id"] for item in response.json()]

    assert communication_a.id in communication_ids


def test_parent_cannot_access_another_parents_communications(alert_test_client):
    client = alert_test_client["client"]
    child_b = alert_test_client["child_b"]

    response = client.get(
        f"/api/children/{child_b.id}/communications/"
    )

    assert response.status_code == 404
    assert response.json()["detail"] == "Child profile not found."
