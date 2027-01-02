from datetime import datetime, time, timezone
from types import SimpleNamespace
from unittest.mock import MagicMock
from notification_worker import process_notification
import notification_worker
from uuid import UUID
from notification_worker import (
    is_quiet_hours,
    get_quiet_hours_end_utc,
    get_claimed_notification,
    claim_notifications
)

def make_preferences(start, end, enabled=True):
    return SimpleNamespace(
        quiet_hours_enabled=enabled,
        quiet_hours_start=start,
        quiet_hours_end=end,
        timezone="Asia/Karachi",
        parent_id=1
    )


def utc_time(hour, minute):
    return datetime(
        2026, 12, 14,
        hour, minute,
        tzinfo=timezone.utc
    )


preferences = make_preferences(time(22, 0), time(7, 0))

# Karachi is UTC+5.
assert is_quiet_hours(preferences, utc_time(17, 0)) is True
assert is_quiet_hours(preferences, utc_time(1, 59)) is True
assert is_quiet_hours(preferences, utc_time(2, 0)) is False
assert is_quiet_hours(preferences, utc_time(16, 59)) is False

# Quiet hours disabled.
disabled = make_preferences(time(22, 0), time(7, 0), False)
assert is_quiet_hours(disabled, utc_time(17, 0)) is False

# Equal start and end means disabled.
equal = make_preferences(time(8, 0), time(8, 0))
assert is_quiet_hours(equal, utc_time(3, 0)) is False

print("All deterministic quiet-hours tests passed.")

# Test quiet-hours end calculation for Karachi.
karachi_preferences = make_preferences(
    time(22, 0),
    time(7, 0)
)

karachi_now = datetime(
    2026, 12, 14, 17, 30,
    tzinfo=timezone.utc
)

karachi_expected_end = datetime(
    2026, 12, 15, 2, 0
)

assert get_quiet_hours_end_utc(
    karachi_preferences,
    karachi_now
) == karachi_expected_end

print("Karachi quiet-hours end test passed.")

# Test London spring daylight-saving transition.
london_preferences = make_preferences(
    time(22, 0),
    time(1, 30)
)

london_preferences.timezone = "Europe/London"

london_now = datetime(
    2026, 3, 29, 0, 30,
    tzinfo=timezone.utc
)

london_expected_end = datetime(
    2026, 3, 29, 1, 0
)

assert get_quiet_hours_end_utc(
    london_preferences,
    london_now
) == london_expected_end

print("London spring DST test passed.")

# Test London autumn daylight-saving transition.
london_autumn_preferences = make_preferences(
    time(22, 0),
    time(1, 30)
)

london_autumn_preferences.timezone = "Europe/London"

london_autumn_now = datetime(
    2026, 10, 24, 23, 30,
    tzinfo=timezone.utc
)

london_autumn_expected_end = datetime(
    2026, 10, 25, 1, 30
)

assert get_quiet_hours_end_utc(
    london_autumn_preferences,
    london_autumn_now
) == london_autumn_expected_end

print("London autumn DST test passed.")

def test_stale_lock_token_cannot_claim_notification():
    db = MagicMock()

    query = db.query.return_value
    filtered_query = query.filter.return_value
    locked_query = filtered_query.with_for_update.return_value

    # Simulate a notification reclaimed with a NEW token.
    locked_query.first.return_value = None

    old_token = "old-worker-token"

    result = get_claimed_notification(
        db,
        notification_id=1,
        expected_lock_token=old_token
    )

    assert result is None

    # Confirm the ownership query filters by the expected token.
    filter_arguments = query.filter.call_args.args

    assert len(filter_arguments) == 3

    print("Stale lock-token rejection test passed.")

def test_current_lock_token_can_claim_notification():
    db = MagicMock()

    notification = SimpleNamespace(
        id=1,
        status="processing",
        lock_token="current-worker-token"
    )

    query = db.query.return_value
    filtered_query = query.filter.return_value
    locked_query = filtered_query.with_for_update.return_value
    locked_query.first.return_value = notification

    result = get_claimed_notification(
        db,
        notification_id=1,
        expected_lock_token="current-worker-token"
    )

    assert result is notification
    assert result.lock_token == "current-worker-token"

    filter_args = query.filter.call_args.args

    assert len(filter_args) == 3
    assert db.query.called
    
    db.commit.assert_not_called()
    db.rollback.assert_not_called()

    print("Current lock-token ownership test passed.")

def test_claim_notifications_assigns_unique_lock_tokens():
    notification1 = SimpleNamespace(
        id=101,
        status="pending",
        attempt_count=0,
        locked_at=None,
        lock_token=None
    )

    notification2 = SimpleNamespace(
        id=102,
        status="pending",
        attempt_count=0,
        locked_at=None,
        lock_token=None
    )

    db = MagicMock()

    query = db.query.return_value
    filtered = query.filter.return_value
    ordered = filtered.order_by.return_value
    locked = ordered.with_for_update.return_value
    limited = locked.limit.return_value

    limited.all.return_value = [
        notification1,
        notification2
    ]

    result = claim_notifications(db)

    assert len(result) == 2

    assert result[0][0] == 101
    assert result[1][0] == 102

    token1 = result[0][1]
    token2 = result[1][1]

    assert str(UUID(token1)) == token1
    assert str(UUID(token2)) == token2
    assert token1 != token2

    assert notification1.status == "processing"
    assert notification2.status == "processing"

    assert notification1.lock_token == token1
    assert notification2.lock_token == token2

    assert notification1.attempt_count == 1
    assert notification2.attempt_count == 1

    db.commit.assert_called_once()
    db.rollback.assert_not_called()

def test_claim_notifications_rolls_back_on_database_error():
    db = MagicMock()

    db.query.side_effect = Exception(
        "Simulated database failure"
    )

    try:
        claim_notifications(db)
        assert False, "Expected database error was not raised"
    except Exception as exc:
        assert str(exc) == "Simulated database failure"

    db.rollback.assert_called_once()
    db.commit.assert_not_called()

def test_old_lock_token_cannot_retrieve_notification():
    db = MagicMock()

    query = db.query.return_value
    filtered = query.filter.return_value
    locked = filtered.with_for_update.return_value
    locked.first.return_value = None

    result = get_claimed_notification(
        db,
        notification_id=101,
        expected_lock_token=str(UUID(int=1))
    )

    assert result is None

    filter_args = query.filter.call_args.args

    assert len(filter_args) == 3
    assert db.query.called


def test_process_notification_marks_successful_delivery(monkeypatch):
    notification = SimpleNamespace(
        id=101,
        parent_id=1,
        alert_id=55,
        notification_type="HIGH_RISK_SAFETY_ALERT",
        title="SafeNetix Safety Alert",
        body="A safety concern needs your attention.",
        status="processing",
        lock_token="test-lock",
        locked_at=datetime.now(timezone.utc),
        attempt_count=1,
        sent_at=None,
        failure_reason=None,
        next_attempt_at=None
    )

    db = MagicMock()

    monkeypatch.setattr(
        notification_worker,
        "get_claimed_notification",
        lambda db, notification_id, lock_token: notification
    )

    monkeypatch.setattr(
        notification_worker,
        "cancel_notification_if_opted_out",
        lambda db, notification: False
    )

    monkeypatch.setattr(
        notification_worker,
        "send_parent_notification",
        lambda **kwargs: {"success": 1, "failure": 0}
    )

    db.query.return_value.filter.return_value.first.return_value = None

    process_notification(db, 101, "test-lock")

    assert notification.status == "sent"
    assert notification.sent_at is not None
    assert notification.lock_token is None
    assert notification.locked_at is None
    assert notification.failure_reason is None

    db.commit.assert_called_once()


def test_process_notification_schedules_retry_on_fcm_failure(monkeypatch):
    notification = SimpleNamespace(
        id=102,
        parent_id=1,
        alert_id=56,
        notification_type="HIGH_RISK_SAFETY_ALERT",
        title="SafeNetix Safety Alert",
        body="A safety concern needs your attention.",
        status="processing",
        lock_token="test-lock",
        locked_at=datetime.now(timezone.utc),
        attempt_count=1,
        sent_at=None,
        failure_reason=None,
        next_attempt_at=None
    )

    db = MagicMock()

    monkeypatch.setattr(
        notification_worker,
        "get_claimed_notification",
        lambda db, notification_id, lock_token: notification
    )

    monkeypatch.setattr(
        notification_worker,
        "cancel_notification_if_opted_out",
        lambda db, notification: False
    )

    monkeypatch.setattr(
        notification_worker,
        "send_parent_notification",
        lambda **kwargs: {"success": 0, "failure": 1}
    )

    db.query.return_value.filter.return_value.first.return_value = None

    process_notification(db, 102, "test-lock")

    assert notification.status == "pending"
    assert notification.next_attempt_at is not None
    assert notification.failure_reason is not None
    assert notification.lock_token is None
    assert notification.locked_at is None

    db.commit.assert_called_once()

def test_process_notification_fails_when_no_active_devices(monkeypatch):
    notification = SimpleNamespace(
        id=103,
        parent_id=1,
        alert_id=57,
        notification_type="HIGH_RISK_SAFETY_ALERT",
        title="SafeNetix Safety Alert",
        body="A safety concern needs your attention.",
        status="processing",
        lock_token="test-lock",
        locked_at=datetime.now(timezone.utc),
        attempt_count=1,
        sent_at=None,
        failure_reason=None,
        next_attempt_at=None
    )

    db = MagicMock()

    monkeypatch.setattr(
        notification_worker,
        "get_claimed_notification",
        lambda db, notification_id, lock_token: notification
    )

    monkeypatch.setattr(
        notification_worker,
        "cancel_notification_if_opted_out",
        lambda db, notification: False
    )

    monkeypatch.setattr(
        notification_worker,
        "send_parent_notification",
        lambda **kwargs: {"success": 0, "failure": 0}
    )

    db.query.return_value.filter.return_value.first.return_value = None

    process_notification(db, 103, "test-lock")

    assert notification.status == "failed"
    assert notification.failure_reason is not None
    assert notification.next_attempt_at is None
    assert notification.lock_token is None
    assert notification.locked_at is None

    db.commit.assert_called_once()