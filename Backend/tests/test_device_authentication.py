
from datetime import datetime, timedelta, timezone
from types import SimpleNamespace

import pytest
from fastapi import HTTPException
from fastapi.security import HTTPAuthorizationCredentials

from app.security import (
    get_current_device,
    generate_device_token,
    hash_device_token,
)


TEST_DEVICE_ID = "7b78c671-46f1-4cad-b7ec-32c04789f68b"


class MockQuery:
    def __init__(self, child):
        self.child = child

    def filter(self, *args):
        return self

    def first(self):
        return self.child


class MockDB:
    def __init__(self, child):
        self.child = child

    def query(self, model):
        return MockQuery(self.child)


def make_child(token=None, expiry=None):
    return SimpleNamespace(
        device_id=TEST_DEVICE_ID,
        device_token_hash=hash_device_token(token) if token else None,
        device_token_expires_at=expiry,
    )


def make_credentials(token):
    return HTTPAuthorizationCredentials(
        scheme="Bearer",
        credentials=token
    )


def test_valid_device_authentication():
    token = generate_device_token()
    child = make_child(token=token)

    result = get_current_device(
        credentials=make_credentials(token),
        device_id=TEST_DEVICE_ID,
        db=MockDB(child)
    )

    assert result is child


def test_invalid_device_id_format():
    with pytest.raises(HTTPException) as exc:
        get_current_device(
            credentials=make_credentials("test-token"),
            device_id="invalid-device-id",
            db=MockDB(None)
        )

    assert exc.value.status_code == 400


def test_unknown_device_id():
    with pytest.raises(HTTPException) as exc:
        get_current_device(
            credentials=make_credentials("test-token"),
            device_id=TEST_DEVICE_ID,
            db=MockDB(None)
        )

    assert exc.value.status_code == 401


def test_invalid_device_token():
    child = make_child(token=generate_device_token())

    with pytest.raises(HTTPException) as exc:
        get_current_device(
            credentials=make_credentials("wrong-token"),
            device_id=TEST_DEVICE_ID,
            db=MockDB(child)
        )

    assert exc.value.status_code == 401


def test_expired_device_token():
    token = generate_device_token()
    expiry = datetime.now(timezone.utc).replace(tzinfo=None) - timedelta(minutes=5)
    child = make_child(token=token, expiry=expiry)

    with pytest.raises(HTTPException) as exc:
        get_current_device(
            credentials=make_credentials(token),
            device_id=TEST_DEVICE_ID,
            db=MockDB(child)
        )

    assert exc.value.status_code == 401


def test_unpaired_device():
    child = make_child(token=None)

    with pytest.raises(HTTPException) as exc:
        get_current_device(
            credentials=make_credentials("test-token"),
            device_id=TEST_DEVICE_ID,
            db=MockDB(child)
        )

    assert exc.value.status_code == 401

def test_missing_device_credentials():
    with pytest.raises(HTTPException) as exc:
        get_current_device(
            credentials=None,
            device_id=TEST_DEVICE_ID,
            db=MockDB(None)
        )

    assert exc.value.status_code == 401