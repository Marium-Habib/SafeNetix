from datetime import datetime, timedelta, timezone

import jwt
import secrets
import hmac
import hashlib
from jwt.exceptions import InvalidTokenError
from uuid import UUID

from argon2 import PasswordHasher
from argon2.exceptions import VerifyMismatchError, VerificationError

from fastapi import Depends, HTTPException, status, Header
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy.orm import Session

from app.config import (
    JWT_SECRET_KEY,
    JWT_ALGORITHM,
    ACCESS_TOKEN_EXPIRE_MINUTES,
    PAIRING_SECRET_KEY
)

from app.database import get_db
from app.models import ParentUser, ChildProfile


password_hasher = PasswordHasher()


def hash_password(password: str) -> str:
    """Convert a plain-text password into an Argon2 hash."""
    return password_hasher.hash(password)


def verify_password(plain_password: str, hashed_password: str) -> bool:
    """Verify a password against its stored Argon2 hash."""
    try:
        return password_hasher.verify(hashed_password, plain_password)
    except (VerifyMismatchError, VerificationError):
        return False

def create_access_token(parent_id: int) -> str:
    """Generate a JWT access token for a parent."""

    expire = datetime.now(timezone.utc) + timedelta(
        minutes=ACCESS_TOKEN_EXPIRE_MINUTES
    )

    payload = {
        "sub": str(parent_id),
        "exp": expire
    }

    token = jwt.encode(
        payload,
        JWT_SECRET_KEY,
        algorithm=JWT_ALGORITHM
    )

    return token

# Extract Bearer token from incoming requests
bearer_scheme = HTTPBearer(auto_error=False)


def get_current_parent(
    credentials: HTTPAuthorizationCredentials = Depends(bearer_scheme),
    db: Session = Depends(get_db)
):
    # Check whether token was provided
    if credentials is None:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Authentication required.",
            headers={"WWW-Authenticate": "Bearer"}
        )

    token = credentials.credentials

    try:
        # Verify and decode JWT token
        payload = jwt.decode(
    token,
    JWT_SECRET_KEY,
    algorithms=[JWT_ALGORITHM],
    options={
        "require": ["sub", "exp"]
    }
)

        # Extract parent ID from token
        parent_id = int(payload.get("sub"))

    except (InvalidTokenError, TypeError, ValueError):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or expired token.",
            headers={"WWW-Authenticate": "Bearer"}
        )

    # Find parent in database
    parent = db.get(ParentUser, parent_id)

    if parent is None:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Parent account not found.",
            headers={"WWW-Authenticate": "Bearer"}
        )

    return parent

device_bearer_scheme = HTTPBearer(auto_error=False)


def get_current_device(
    credentials: HTTPAuthorizationCredentials = Depends(device_bearer_scheme),
    device_id: str = Header(..., alias="X-Device-ID"),
    db: Session = Depends(get_db)
) -> ChildProfile:
    try:
        parsed_device_id = UUID(device_id)

        if parsed_device_id.version != 4:
            raise ValueError("Device ID must be UUID4.")

        device_id = str(parsed_device_id)

    except ValueError:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Invalid device ID format."
        )

    # 1. Check whether a device token was provided
    if credentials is None:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Device authentication required."
        )

    token = credentials.credentials

    # 2. Find the registered device
    child = db.query(ChildProfile).filter(
        ChildProfile.device_id == device_id
    ).first()

    if child is None or not child.device_token_hash:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or unpaired device."
        )

    # 3. Verify the device token
    if not verify_device_token(token, child.device_token_hash):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid device authentication token."
        )

    # 4. Check expiry if an expiry date exists
    if child.device_token_expires_at is not None:
        now = datetime.now(timezone.utc).replace(tzinfo=None)

        if child.device_token_expires_at <= now:
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Device authentication token has expired."
            )

    return child

def generate_pairing_code() -> str:
    """Generate a secure 8-digit pairing code."""
    return f"{secrets.randbelow(100_000_000):08d}"


def hash_pairing_code(code: str) -> str:
    """Create an HMAC-SHA256 hash of a pairing code."""
    return hmac.new(
        PAIRING_SECRET_KEY.encode("utf-8"),
        code.encode("utf-8"),
        hashlib.sha256
    ).hexdigest()


def verify_pairing_code(code: str, stored_hash: str) -> bool:
    """Securely compare a submitted pairing code with its stored hash."""
    calculated_hash = hash_pairing_code(code)

    return hmac.compare_digest(calculated_hash, stored_hash)

def generate_device_token() -> str:
    """Generate a cryptographically secure device authentication token."""
    return secrets.token_urlsafe(48)


def hash_device_token(token: str) -> str:
    """Store only the SHA-256 hash of the device token."""
    return hashlib.sha256(token.encode("utf-8")).hexdigest()


def verify_device_token(token: str, stored_hash: str) -> bool:
    """Safely verify a device token against its stored hash."""
    calculated_hash = hash_device_token(token)
    return hmac.compare_digest(calculated_hash, stored_hash)