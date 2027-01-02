
import uuid

from fastapi.testclient import TestClient

from app.database import SessionLocal
from app.models import LoginRateLimit
from main import (
    app,
    get_db,
    hash_login_rate_limit_key
)


def override_get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()


def test_login_endpoint_rate_limit():
    unique_id = uuid.uuid4().hex[:8]

    test_email = f"rate-limit-{unique_id}@example.com"
    ip_number = uuid.uuid4().int

    test_ip = ".".join(
        str((ip_number >> shift) & 255)
        for shift in (24, 16, 8, 0)
    )

    email_ip_key = hash_login_rate_limit_key(
        f"email_ip:{test_email}:{test_ip}"
    )
    ip_key = hash_login_rate_limit_key(
        f"ip:{test_ip}"
    )

    app.dependency_overrides[get_db] = override_get_db

    try:
        with TestClient(
            app,
            client=(test_ip, 12345)
        ) as client:

            print("Testing actual parent login endpoint...")
            print(f"Test client identifier: {test_ip}")

            for attempt in range(1, 6):
                response = client.post(
                    "/api/parents/login/",
                    json={
                        "email": test_email,
                        "password": "WrongPassword123!"
                    }
                )
                print(f"Attempt {attempt}: HTTP {response.status_code}")
                print("Response detail:", response.json())
                
                    
                assert response.status_code == 401
                print(f"Attempt {attempt}: 401 Unauthorized")

            response = client.post(
                "/api/parents/login/",
                json={
                    "email": test_email,
                    "password": "WrongPassword123!"
                }
            )

            assert response.status_code == 429
            print("Attempt 6: 429 Too Many Requests")

            print("SUCCESS: Login endpoint rate limiting works!")

    finally:
        app.dependency_overrides.pop(get_db, None)

        cleanup_db = SessionLocal()
        try:
            cleanup_db.query(LoginRateLimit).filter(
                LoginRateLimit.key_hash.in_(
                    [email_ip_key, ip_key]
                )
            ).delete(synchronize_session=False)

            cleanup_db.commit()
        finally:
            cleanup_db.close()
