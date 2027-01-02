import sys
from pathlib import Path
from datetime import datetime, timedelta, timezone

from sqlalchemy import or_

# Project root ko Python import path mein add karna
PROJECT_ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(PROJECT_ROOT))

from app.database import SessionLocal
from app.models import LoginRateLimit


CLEANUP_WINDOW_MINUTES = 15


def cleanup_expired_login_rate_limits():
    db = SessionLocal()

    try:
        now = datetime.now(timezone.utc).replace(tzinfo=None)

        cutoff_time = now - timedelta(
            minutes=CLEANUP_WINDOW_MINUTES
        )

        deleted_count = (
            db.query(LoginRateLimit)
            .filter(
                LoginRateLimit.window_started_at <= cutoff_time,
                or_(
                    LoginRateLimit.blocked_until.is_(None),
                    LoginRateLimit.blocked_until <= now
                )
            )
            .delete(synchronize_session=False)
        )

        db.commit()

        print(
            f"Login rate-limit cleanup completed. "
            f"Deleted records: {deleted_count}"
        )

    except Exception:
        db.rollback()
        raise

    finally:
        db.close()


if __name__ == "__main__":
    cleanup_expired_login_rate_limits()