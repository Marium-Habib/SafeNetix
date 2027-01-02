import uuid

from app.database import SessionLocal
from app.models import LoginRateLimit
from main import (
    record_failed_login_attempt,
    is_login_rate_limited,
    hash_login_rate_limit_key
)


def test_login_rate_limit():
    db = SessionLocal()

    test_key = hash_login_rate_limit_key(
        f"test:{uuid.uuid4()}"
    )

    try:
        print("Testing failed login attempts...")

        for attempt in range(1, 6):
            record_failed_login_attempt(db, test_key)
            db.commit()
            print(f"Attempt {attempt} recorded.")

        blocked = is_login_rate_limited(db, test_key)

        assert blocked is True, "Rate limit did not activate!"

        print("SUCCESS: Login blocked after 5 failed attempts.")

    finally:
        db.query(LoginRateLimit).filter(
            LoginRateLimit.key_hash == test_key
        ).delete()

        db.commit()
        db.close()