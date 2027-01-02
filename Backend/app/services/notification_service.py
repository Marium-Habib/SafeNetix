
import logging

from firebase_admin import messaging
from sqlalchemy.orm import Session

from app.models import ParentDevice


logger = logging.getLogger(__name__)


def send_parent_notification(
    db: Session,
    parent_id: int,
    title: str,
    body: str,
    data: dict | None = None
) -> dict:
    """
    Send an FCM notification to all active devices
    registered by a parent.

    Database transaction management is handled by the caller.
    """

    devices = (
        db.query(ParentDevice)
        .filter(
            ParentDevice.parent_id == parent_id,
            ParentDevice.is_active.is_(True)
        )
        .all()
    )

    if not devices:
        logger.info(
            "No active FCM devices found for parent_id=%s",
            parent_id
        )
        return {
            "success": 0,
            "failure": 0,
            "message": "No active devices registered."
        }

    success_count = 0
    failure_count = 0

    for device in devices:
        try:
            message = messaging.Message(
                notification=messaging.Notification(
                    title=title,
                    body=body
                ),
                data={
                    str(key): str(value)
                    for key, value in (data or {}).items()
                },
                token=device.fcm_token
            )

            messaging.send(message)
            success_count += 1

        except messaging.UnregisteredError:
            device.is_active = False
            failure_count += 1

            logger.warning(
                "Deactivated unregistered FCM token for device_id=%s",
                device.device_id
            )

        except Exception:
            failure_count += 1

            logger.exception(
                "FCM notification failed for device_id=%s",
                device.device_id
            )

    return {
        "success": success_count,
        "failure": failure_count,
        "message": "Notification sending completed."
    }
