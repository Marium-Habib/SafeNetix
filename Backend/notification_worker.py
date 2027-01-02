import logging
import time

from datetime import datetime, timezone, timedelta
from zoneinfo import ZoneInfo

from sqlalchemy.orm import Session
from sqlalchemy import and_, or_
from app.database import SessionLocal
from app.firebase import initialize_firebase
from app.models import Notification, ParentPreference, ParentDevice
from app.services.notification_service import send_parent_notification

from uuid import uuid4

# Notification worker configuration
POLL_INTERVAL_SECONDS = 5
MAX_ATTEMPTS = 5
LOCK_TIMEOUT_SECONDS = 120
BATCH_SIZE = 10

RETRY_DELAYS_SECONDS = [
    30,
    120,
    300,
    900
]

def is_quiet_hours(
    preferences: ParentPreference,
    now_utc: datetime | None = None
) -> bool:
    """
    Check whether the parent is currently within quiet hours
    using their configured IANA timezone.
    """

    if not preferences.quiet_hours_enabled:
        return False

    if (
        preferences.quiet_hours_start is None
        or preferences.quiet_hours_end is None
    ):
        return False

    try:
        parent_timezone = ZoneInfo(preferences.timezone)
    except Exception:
        logging.exception(
            "Invalid timezone for parent_id=%s",
            preferences.parent_id
        )
        # Fail safely: do not suppress safety notifications.
        return False

    if now_utc is None:
        now_utc = datetime.now(timezone.utc)

    if now_utc.tzinfo is None:
        raise ValueError("now_utc must be timezone-aware.")

    local_now = now_utc.astimezone(parent_timezone)
    current_time = local_now.time().replace(tzinfo=None)

    quiet_start = preferences.quiet_hours_start
    quiet_end = preferences.quiet_hours_end

    # Equal start and end times mean quiet hours are not active.
    if quiet_start == quiet_end:
        return False

    # Quiet hours within the same day.
    if quiet_start < quiet_end:
        return quiet_start <= current_time < quiet_end

    # Quiet hours crossing midnight.
    return current_time >= quiet_start or current_time < quiet_end

def get_quiet_hours_end_utc(
    preferences: ParentPreference,
    now_utc: datetime | None = None
) -> datetime | None:
    """
    Calculate the next quiet-hours end time in UTC.

    Returns None if quiet hours are disabled or currently inactive.
    """

    if not is_quiet_hours(preferences, now_utc):
        return None

    if now_utc is None:
        now_utc = datetime.now(timezone.utc)

    parent_timezone = ZoneInfo(preferences.timezone)
    local_now = now_utc.astimezone(parent_timezone)

    quiet_start = preferences.quiet_hours_start
    quiet_end = preferences.quiet_hours_end

    end_date = local_now.date()

    if quiet_start > quiet_end:
        if local_now.time().replace(tzinfo=None) >= quiet_start:
            end_date += timedelta(days=1)

    target_local = datetime.combine(end_date, quiet_end)

    # Handle daylight-saving transitions:
    # choose the later occurrence for ambiguous local times,
    # and move forward to a valid time if the target does not exist.
    for minute_offset in range(181):
        candidate = target_local + timedelta(minutes=minute_offset)
        valid_candidates = []

        for fold in (0, 1):
            aware_candidate = candidate.replace(
                tzinfo=parent_timezone,
                fold=fold
            )

            round_trip = (
                aware_candidate
                .astimezone(timezone.utc)
                .astimezone(parent_timezone)
                .replace(tzinfo=None)
            )

            if round_trip == candidate:
                valid_candidates.append(aware_candidate)

        if valid_candidates:
            latest_candidate = max(
                valid_candidates,
                key=lambda value: value.astimezone(timezone.utc)
            )

            return (
                latest_candidate
                .astimezone(timezone.utc)
                .replace(tzinfo=None)
            )

    raise ValueError(
        "Could not resolve quiet-hours end time."
    )

def defer_notification_until_quiet_hours_end(
    notification: Notification,
    preferences: ParentPreference
) -> bool:
    """
    Defer a notification until the parent's quiet hours end.
    """

    release_time = get_quiet_hours_end_utc(preferences)

    if release_time is None:
        return False

    notification.status = "deferred"
    notification.scheduled_at = release_time
    notification.locked_at = None
    notification.lock_token = None
    notification.next_attempt_at = None
    notification.failure_reason = (
        "Deferred until parent quiet hours end."
    )

    logging.info(
        "Notification %s deferred until %s UTC.",
        notification.id,
        release_time
    )

    return True


def get_parent_notification_preference(
    db: Session,
    parent_id: int
) -> bool:
    """
    Check whether the parent has enabled safety notifications.

    If no preference record exists, use the enabled default.
    """

    preferences = (
        db.query(ParentPreference)
        .filter(ParentPreference.parent_id == parent_id)
        .first()
    )

    if preferences is None:
        return True

    return bool(preferences.notify_potential_concerns)

def claim_notifications(
    db: Session
) -> list[tuple[int, str]]:
    """
    Atomically claim eligible notifications for processing.

    MySQL SKIP LOCKED prevents multiple workers from
    claiming the same notification simultaneously.
    """

    now_utc = datetime.now(timezone.utc).replace(
        tzinfo=None,
        microsecond=0
    )

    expired_lock_time = (
        now_utc - timedelta(seconds=LOCK_TIMEOUT_SECONDS)
    )

    try:
        eligible_notifications = (
            db.query(Notification)
            .filter(
                Notification.attempt_count < MAX_ATTEMPTS,
                or_(
                    # Normal pending notifications.
                    and_(
                        Notification.status == "pending",
                        or_(
                            Notification.scheduled_at.is_(None),
                            Notification.scheduled_at <= now_utc
                        ),
                        or_(
                            Notification.next_attempt_at.is_(None),
                            Notification.next_attempt_at <= now_utc
                        )
                    ),

                    # Deferred notifications whose quiet hours have ended.
                    and_(
                        Notification.status == "deferred",
                        Notification.scheduled_at.isnot(None),
                        Notification.scheduled_at <= now_utc
                    ),

                    # Notifications abandoned by a previous worker.
                    and_(
                        Notification.status == "processing",
                        or_(
                            Notification.locked_at.is_(None),
                            Notification.locked_at <= expired_lock_time
                        )
                    )
                )
            )
            .order_by(
                Notification.created_at.asc(),
                Notification.id.asc()
            )
            .with_for_update(skip_locked=True)
            .limit(BATCH_SIZE)
            .all()
        )

        claimed_notifications = []

        for notification in eligible_notifications:
            lock_token = str(uuid4())

            notification.status = "processing"
            notification.locked_at = now_utc
            notification.lock_token = lock_token

            # A claimed attempt counts toward the retry limit.
            notification.attempt_count += 1

            claimed_notifications.append(
                (notification.id, lock_token)
            )

        db.commit()

        return claimed_notifications

    except Exception:
        db.rollback()

        logging.exception(
            "Failed to claim pending notifications."
        )

        raise

    
def mark_exhausted_notifications_failed(db: Session) -> int:
    """
    Mark abandoned processing notifications as failed
    when their maximum delivery attempts are exhausted.
    """

    now_utc = datetime.now(timezone.utc).replace(tzinfo=None)

    expired_lock_time = (
        now_utc - timedelta(seconds=LOCK_TIMEOUT_SECONDS)
    )

    try:
        failed_count = (
            db.query(Notification)
            .filter(
                Notification.status == "processing",
                Notification.attempt_count >= MAX_ATTEMPTS,
                or_(
                    Notification.locked_at.is_(None),
                    Notification.locked_at <= expired_lock_time
                )
            )
            .update(
                {
                    Notification.status: "failed",
                    Notification.locked_at: None,
                    Notification.lock_token: None,
                    Notification.failure_reason:
                        "Maximum attempts exhausted after worker interruption."
                },
                synchronize_session=False
            )
        )

        db.commit()

        return failed_count

    except Exception:
        db.rollback()

        logging.exception(
            "Failed to clean up exhausted notifications."
        )

        raise


def cancel_notification_if_opted_out(
    db: Session,
    notification: Notification
) -> bool:
    """
    Cancel a notification if the parent has disabled
    safety notifications.

    The caller controls the database transaction.
    """

    notifications_enabled = get_parent_notification_preference(
        db,
        notification.parent_id
    )

    if notifications_enabled:
        return False

    notification.status = "cancelled"
    notification.locked_at = None
    notification.lock_token = None
    notification.failure_reason = (
        "Cancelled because parent disabled safety notifications."
    )

    logging.info(
        "Notification %s marked for cancellation due to parent preference.",
        notification.id
    )

    return True



def get_claimed_notification(
    db: Session,
    notification_id: int,
    expected_lock_token: str
) -> Notification | None:
    notification = (
        db.query(Notification)
        .filter(
            Notification.id == notification_id,
            Notification.status == "processing",
            Notification.lock_token == expected_lock_token
        )
        .with_for_update()
        .first()
    )
    return notification


def schedule_notification_retry(
    notification: Notification,
    error_message: str
) -> None:
    """
    Schedule the next retry using configured backoff delays.
    """

    if notification.attempt_count >= MAX_ATTEMPTS:
        notification.status = "failed"
        notification.locked_at = None
        notification.lock_token = None
        notification.next_attempt_at = None
        notification.failure_reason = error_message
    else:
        retry_index = min(
            max(notification.attempt_count - 1, 0),
            len(RETRY_DELAYS_SECONDS) - 1
        )

        retry_delay = RETRY_DELAYS_SECONDS[retry_index]

        notification.status = "pending"
        notification.locked_at = None
        notification.lock_token = None
        notification.next_attempt_at = (
            datetime.now(timezone.utc).replace(tzinfo=None)
            + timedelta(seconds=retry_delay)
        )
        notification.failure_reason = error_message

def get_notification_risk_level(
    notification: Notification
) -> str | None:
    """
    Extract and validate the risk level from notification_type.
    """

    risk_level = notification.notification_type.split(
        "_",
        maxsplit=1
    )[0].upper()

    if risk_level in {"MEDIUM", "HIGH", "SEVERE"}:
        return risk_level

    logging.error(
        "Unsupported notification type for notification_id=%s",
        notification.id
    )

    return None

def should_defer_for_quiet_hours(
    risk_level: str,
    preferences: ParentPreference,
    now_utc: datetime | None = None
) -> bool:
    """
    Only MEDIUM and HIGH notifications are deferred
    during quiet hours. SEVERE always bypasses them.
    """

    if risk_level == "SEVERE":
        return False

    if risk_level not in {"MEDIUM", "HIGH"}:
        return False

    return is_quiet_hours(preferences, now_utc)


def process_notification(
    db: Session,
    notification_id: int,
    lock_token: str
) -> None:
    """
    Process one claimed notification and deliver it through FCM.
    """

    notification = get_claimed_notification(
        db,
        notification_id,
        lock_token
    )

    if notification is None:
        logging.warning(
            "Notification %s is no longer owned by this worker.",
            notification_id
        )
        return

    try:
        # Recheck the parent's latest notification preference.
        if cancel_notification_if_opted_out(db, notification):
            db.commit()
            return

        preferences = (
            db.query(ParentPreference)
            .filter(
                ParentPreference.parent_id == notification.parent_id
            )
            .first()
        )

        risk_level = get_notification_risk_level(notification)

        if risk_level is None:
            notification.status = "failed"
            notification.failure_reason = "Unsupported notification risk level."
            notification.locked_at = None
            notification.lock_token = None
            db.commit()
            return

        if preferences is not None and should_defer_for_quiet_hours(
            risk_level,
            preferences
        ):
            if defer_notification_until_quiet_hours_end(
                notification,
                preferences
            ):
                db.commit()
                return

    # Quiet hours ended before deferral was applied.
    # Continue with notification delivery.

        # Send only the alert identifier, never message content.
        result = send_parent_notification(
            db=db,
            parent_id=notification.parent_id,
            title=notification.title,
            body=notification.body,
            data={
                "alert_id": str(notification.alert_id)
            } if notification.alert_id is not None else {}
        )

        success_count = result.get("success", 0)
        failure_count = result.get("failure", 0)

        if success_count > 0:
            notification.status = "sent"
            notification.sent_at = datetime.now(timezone.utc).replace(
                tzinfo=None
            )
            notification.failure_reason = None
            notification.next_attempt_at = None

        elif failure_count > 0:
            schedule_notification_retry(
                notification,
                "FCM delivery failed on all active devices."
            )

        else:
            # No active devices registered: do not retry indefinitely.
            notification.status = "failed"
            notification.failure_reason = (
                "No active parent devices registered."
            )
            notification.next_attempt_at = None

        notification.locked_at = None
        notification.lock_token = None

        db.commit()

        logging.info(
            "Notification %s processed: success=%s failure=%s",
            notification_id,
            success_count,
            failure_count
        )

    except Exception as exc:
        db.rollback()

        logging.exception(
            "Notification %s processing failed.",
            notification_id
        )

        # Only retry if this worker still owns the notification.
        try:
            notification = get_claimed_notification(
                db,
                notification_id,
                lock_token
            )

            if notification is not None:
                schedule_notification_retry(
                    notification,
                    str(exc)[:1000]
                )
                db.commit()

        except Exception:
            db.rollback()
            logging.exception(
                "Could not schedule retry for notification %s.",
                notification_id
            )


def run_worker():
    """
    Continuously poll and process pending parent notifications.
    """

    initialize_firebase()

    logging.info("SafeNetix notification worker started.")

    while True:
        db = SessionLocal()

        try:
            failed_count = mark_exhausted_notifications_failed(db)

            if failed_count:
                logging.warning(
                    "Marked %s exhausted notifications as failed.",
                    failed_count
                )

            claimed_notifications = claim_notifications(db)

        except Exception:
            logging.exception("Notification polling failed.")
            claimed_notifications = []

        finally:
            db.close()

        for notification_id, lock_token in claimed_notifications:
            processing_db = SessionLocal()

            try:
                process_notification(
                    processing_db,
                    notification_id,
                    lock_token
                )

            except Exception:
                logging.exception(
                    "Unexpected error processing notification %s.",
                    notification_id
                )

            finally:
                processing_db.close()

        if not claimed_notifications:
            time.sleep(POLL_INTERVAL_SECONDS)


if __name__ == "__main__":
    logging.basicConfig(level=logging.INFO)
    run_worker()
