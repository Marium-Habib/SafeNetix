import logging
import secrets
import hashlib
import hmac
from app.firebase import initialize_firebase
from app.config import LOGIN_RATE_LIMIT_SECRET_KEY, PASSWORD_RESET_BASE_URL
from datetime import datetime, timedelta, timezone
from fastapi import FastAPI, Depends, HTTPException, status, Request
from sqlalchemy.orm import Session
from sqlalchemy import func, case
from sqlalchemy.dialects.mysql import insert as mysql_insert
from sqlalchemy.exc import SQLAlchemyError, IntegrityError
from fastapi.responses import HTMLResponse
from app.database import get_db
from app.models import (
    ParentUser,
    ChildProfile,
    CommunicationRecord,
    RiskResult,
    Alert,
    ParentPreference,
    ParentDevice,
    LoginRateLimit,
    PasswordResetToken,
    Notification
)
from app.schemas import (
    CommunicationCreate,
    CommunicationResponse,
    ParentRegister,
    ParentLogin,
    ParentAuthResponse,
    ParentResponse,
    TokenResponse,
    ChildCreate,
    ChildUpdate,
    ChildResponse,
    ParentUpdate,
    ConsentResponse,
    ConsentUpdate,
    AlertUpdate,
    AlertResponse,
    ChildConsentUpdate,
    ChildMonitoringUpdate,
    ChildConsentResponse,
    PairingCodeResponse,
    DevicePairRequest,
    AlertDetailResponse,
    ChatLineResponse,
    ParentPreferencesResponse,
    ParentPreferencesUpdate,
    DevicePairResponse,
    ParentDeviceRegister,
    ParentDeviceResponse,
    PasswordResetRequest,
    PasswordResetConfirm,
    ChildDetailsResponse,
    ChangePasswordRequest
)
from app.security import (
    hash_password,
    verify_password,
    create_access_token,
    get_current_parent,
    get_current_device,
    generate_pairing_code,
    hash_pairing_code,
    verify_pairing_code,
    generate_device_token,
    hash_device_token,
)

from app.services.email_service import send_email
from app.services.ai_analyzer import analyze_message

# Server-side logging
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)


# FastAPI application
app = FastAPI(
    title="SafeNetix Backend",
    description="Backend API for the SafeNetix child online safety platform.",
    version="1.1.0"
)
# Firebase Admin SDK initialization
initialize_firebase()


@app.get("/")
def read_root():
    return {
        "message": "Welcome to SafeNetix Backend API!",
        "status": "running"
    }


# Receive and save communication records


RISK_SCORE_MAPPING = {
    "LOW": 20,
    "MEDIUM": 60,
    "HIGH": 90,
    "SEVERE": 100
}

@app.post(
    "/api/communications/",
    status_code=status.HTTP_201_CREATED,
    responses={
        403: {"description": "Device, consent, or monitoring permission is missing."},
        400: {"description": "Platform mismatch."}
    }
)
def create_communication(
    data: CommunicationCreate,
    child: ChildProfile = Depends(get_current_device),
    db: Session = Depends(get_db)
):
    # 1. Verify that this device is authorized for the requested child
    if data.child_id != child.id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Device is not authorized for this child."
        )

    # 2. Verify parent-level consent
    parent = db.get(ParentUser, child.parent_id)

    if parent is None or not parent.consent_accepted:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Parent consent is required."
        )

    # 3. Verify child-level consent
    if not child.consent_granted:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Child consent is required before collecting communications."
        )

    # 4. Verify monitoring is active
    if not child.monitoring_active:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Monitoring is currently disabled for this child."
        )

    # 5. Verify media-specific permission
    if data.modality in ("voice", "video") and not child.media_capture_allowed:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Voice/video capture permission has not been granted."
        )

    # 6. Verify configured platform
    if data.platform.strip().lower() != child.platform.strip().lower():
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Communication platform does not match the child's configured platform."
        )

    try:
        
        new_record = CommunicationRecord(
            child_id=child.id,
            sender=data.sender,
            message_content=data.message_content,
            platform=child.platform,
            modality=data.modality,
            conversation_id=data.conversation_id,
            analysis_status=(
                "pending" if data.modality == "text"
                else "not_applicable"
            )
        )

        db.add(new_record)
        db.commit()
        db.refresh(new_record)

        record_id = new_record.id


        if data.modality == "text":
            try:
                ai_result = analyze_message(new_record.message_content)

                new_record.detected_language = ai_result["language"]
                risk_level = ai_result["risk_level"]
                classification = ai_result["classification"]

                risk_result = RiskResult(
                    record_id=record_id,
                    risk_score=RISK_SCORE_MAPPING[risk_level],
                    risk_category=risk_level,
                    classification=classification,
                    requires_context=ai_result["requires_context"],
                    explanation=ai_result["explanation"],
                    detected_indicators=ai_result["safety_indicators"]
                )

                new_record.analysis_status = "completed"

                db.add(risk_result)
                db.commit()
                db.refresh(risk_result)

                alert = None

                if classification in {
                    "ABUSIVE",
                    "THREAT",
                    "SUSPICIOUS"
                }:
                    alert = Alert(
                        risk_result_id=risk_result.id
                    )

                    db.add(alert)
                    db.commit()
                    db.refresh(alert)

                    logger.info(
                        "Parent alert created. Risk Result ID: %s",
                        risk_result.id
                    )

                # Queue safety notifications for background worker delivery.
                if risk_level in {"MEDIUM", "HIGH", "SEVERE"} and alert is not None:
                    try:
                        preferences = (
                            db.query(ParentPreference)
                            .filter(
                                ParentPreference.parent_id == child.parent_id
                            )
                            .first()
                        )

                        # Respect parent notification preference.
                        # If no preferences row exists, use enabled default.
                        notifications_enabled = (
                            preferences.notify_potential_concerns
                            if preferences is not None
                            else True
                        )

                        if notifications_enabled:
                            dedupe_key = (
                                f"{risk_level.lower()}-risk-alert-{alert.id}"
                            )

                            existing_notification = (
                                db.query(Notification)
                                .filter(
                                    Notification.dedupe_key == dedupe_key
                                )
                                .first()
                            )

                            if existing_notification is None:
                                notification = Notification(
                                    parent_id=child.parent_id,
                                    alert_id=alert.id,
                                    notification_type=(
                                        f"{risk_level}_RISK_SAFETY_ALERT"
                                    ),
                                    title=(
                                        f"SafeNetix - {risk_level.title()} "
                                        "Risk Safety Alert"
                                    ),
                                    body=(
                                        f"A {risk_level.lower()}-risk safety "
                                        "concern was detected. "
                                        "Open SafeNetix to review."
                                    ),
                                    status="pending",
                                    dedupe_key=dedupe_key,
                                    payload={"alert_id": str(alert.id)}
                                )

                                db.add(notification)
                                db.commit()
                                db.refresh(notification)

                                logger.info(
                                    "%s-risk notification queued. "
                                    "Notification ID: %s",
                                    risk_level,
                                    notification.id
                                )

                    except Exception:
                        db.rollback()

                        logger.exception(
                            "Safety notification queueing failed. "
                            "Alert ID: %s",
                            alert.id
                        )

                logger.info(
                    "AI analysis saved. Record ID: %s, Classification: %s",
                    record_id,
                    classification
                )

            
            except Exception:
                db.rollback()

                try:
                    failed_record = db.get(CommunicationRecord, record_id)

                    if (
                        failed_record is not None
                        and failed_record.analysis_status == "pending"
                    ):
                        failed_record.analysis_status = "failed"
                        db.commit()

                except SQLAlchemyError:
                    db.rollback()

                    logger.exception(
                        "Could not save failed analysis status for record ID: %s",
                        record_id
                    )

                logger.exception(
                    "AI analysis failed for communication record ID: %s",
                    record_id
                )


        logger.info(
            "Communication record created. Record ID: %s",
            record_id
        )

        final_record = db.get(CommunicationRecord, record_id)

        return {
            "status": "success",
            "message": "Communication record saved successfully!",
            "record_id": record_id,
            "analysis_status": (
                final_record.analysis_status
                if final_record is not None
                else "unknown"
            )
        }

    except SQLAlchemyError:
        db.rollback()

        logger.exception(
            "Database error while saving communication record."
        )

        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Unable to save communication record."
        )


@app.post(
    "/api/parents/register/",
    status_code=status.HTTP_201_CREATED,
    response_model=ParentAuthResponse
)
def register_parent(
    data: ParentRegister,
    db: Session = Depends(get_db)
):
    email = str(data.email).strip().lower()

    if not data.consent_accepted:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Parent consent is required."
        )

    try:
        existing_parent = db.query(ParentUser).filter(
            ParentUser.email == email
        ).first()

        if existing_parent:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="An account with this email already exists."
            )

        new_parent = ParentUser(
            full_name=data.full_name.strip(),
            email=email,
            hashed_password=hash_password(data.password),
            consent_accepted=True,
            consent_at=datetime.now(timezone.utc).replace(tzinfo=None)
        )

        db.add(new_parent)
        db.commit()
        db.refresh(new_parent)

        # Generate token immediately after registration
        access_token = create_access_token(new_parent.id)

        logger.info(
            "Parent account created. Parent ID: %s",
            new_parent.id
        )

        return {
            "status": "success",
            "message": "Parent account created successfully!",
            "parent": new_parent,
            "access_token": access_token,
            "token_type": "bearer"
        }

    except HTTPException:
        db.rollback()
        raise

    except IntegrityError:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="An account with this email already exists."
        )

    except SQLAlchemyError:
        db.rollback()
        logger.exception("Database error during parent registration.")

        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Unable to create parent account."
        )


def hash_login_rate_limit_key(value: str) -> str:
    return hmac.new(
        LOGIN_RATE_LIMIT_SECRET_KEY.encode("utf-8"),
        value.encode("utf-8"),
        hashlib.sha256
    ).hexdigest()
MAX_LOGIN_ATTEMPTS = 5
LOGIN_RATE_LIMIT_WINDOW_MINUTES = 15
LOGIN_RATE_LIMIT_BLOCK_MINUTES = 15

def is_login_rate_limited(db: Session, key_hash: str) -> bool:
    now = datetime.now(timezone.utc).replace(tzinfo=None)

    blocked_record = db.query(LoginRateLimit).filter(
        LoginRateLimit.key_hash == key_hash,
        LoginRateLimit.blocked_until > now
    ).first()

    return blocked_record is not None
def record_failed_login_attempt(db: Session, key_hash: str):
    now = datetime.now(timezone.utc).replace(tzinfo=None)
    window_start = now - timedelta(
        minutes=LOGIN_RATE_LIMIT_WINDOW_MINUTES
    )
    blocked_until = now + timedelta(
        minutes=LOGIN_RATE_LIMIT_BLOCK_MINUTES
    )

    stmt = mysql_insert(LoginRateLimit).values(
        key_hash=key_hash,
        attempts=1,
        window_started_at=now,
        blocked_until=None
    )

    stmt = stmt.on_duplicate_key_update(
        blocked_until=case(
            (LoginRateLimit.window_started_at <= window_start, None),
            (
                LoginRateLimit.attempts >= MAX_LOGIN_ATTEMPTS,
                blocked_until
            ),
            else_=LoginRateLimit.blocked_until
        ),
        attempts=case(
            (LoginRateLimit.window_started_at <= window_start, 1),
            else_=LoginRateLimit.attempts + 1
        ),
        window_started_at=case(
            (LoginRateLimit.window_started_at <= window_start, now),
            else_=LoginRateLimit.window_started_at
        )
    )

    db.execute(stmt)
@app.post(
    "/api/parents/login/",
    response_model=ParentAuthResponse
)
def login_parent(
    data: ParentLogin,
    request: Request,
    db: Session = Depends(get_db)
):
    try:
        email = str(data.email).strip().lower()
        client_ip = request.client.host if request.client else "unknown"
        email_ip_key = hash_login_rate_limit_key(f"email_ip:{email}:{client_ip}")
        ip_key = hash_login_rate_limit_key(f"ip:{client_ip}")
        if (
            is_login_rate_limited(db, email_ip_key)
            or is_login_rate_limited(db, ip_key)
        ):
            raise HTTPException(
                status_code=status.HTTP_429_TOO_MANY_REQUESTS,
                detail="Too many failed login attempts. Please try again later."
            )
        parent = db.query(ParentUser).filter(
            ParentUser.email == email
        ).first()

        if parent is None or not verify_password(
            data.password,
            parent.hashed_password
        ):
            record_failed_login_attempt(db, email_ip_key)
            record_failed_login_attempt(db, ip_key)
            db.commit()
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Invalid email or password."
            )
        db.query(LoginRateLimit).filter(
            LoginRateLimit.key_hash == email_ip_key
        ).delete(synchronize_session=False)
        
        db.commit()
        access_token = create_access_token(parent.id)

        logger.info(
            "Parent login successful. Parent ID: %s",
            parent.id
        )

        return {
            "status": "success",
            "message": "Login successful!",
            "parent": parent,
            "access_token": access_token,
            "token_type": "bearer"
        }

    except HTTPException:
        raise

    except SQLAlchemyError:
        db.rollback()
        logger.exception("Database error during parent login.")

        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Unable to process login."
        )


@app.post("/api/parents/forgot-password/")
def forgot_password(
    data: PasswordResetRequest,
    db: Session = Depends(get_db)
):
    email = str(data.email).strip().lower()

    generic_response = {
        "status": "success",
        "message": "If an account exists with this email, password reset instructions will be sent."
    }

    try:
        parent = db.query(ParentUser).filter(
            ParentUser.email == email
        ).first()

        if parent is None:
            return generic_response

        # Invalidate previous unused reset tokens.
        db.query(PasswordResetToken).filter(
            PasswordResetToken.parent_id == parent.id,
            PasswordResetToken.used_at.is_(None)
        ).update(
            {"used_at": datetime.now(timezone.utc)},
            synchronize_session=False
        )

        # Generate a secure, single-use reset token.
        raw_token = secrets.token_urlsafe(32)

        token_hash = hashlib.sha256(
            raw_token.encode("utf-8")
        ).hexdigest()

        reset_token = PasswordResetToken(
            parent_id=parent.id,
            token_hash=token_hash,
            expires_at=datetime.now(timezone.utc) + timedelta(minutes=15)
        )

        db.add(reset_token)

        reset_link = (
            f"{PASSWORD_RESET_BASE_URL}/reset-password"
            f"?token={raw_token}"
        )

        email_body = (
            f"Dear {parent.full_name},\n\n"
            "We received a request to reset the password "
            "for your SafeNetix account.\n\n"
            "To set a new password, click the link below:\n\n"
            f"{reset_link}\n\n"
            "For your security, this link expires in 15 minutes.\n\n"
            "If you didn't ask to reset your password, you can "
            "safely ignore this email—your account remains secure.\n\n"
            "Best regards,\n"
            "The SafeNetix Team"
        )

        send_email(
            to_email=email,
            subject="SafeNetix Password Reset",
            body=email_body
        )
        
        db.commit()

        return generic_response

    except SQLAlchemyError:
        db.rollback()
        logger.exception("Database error during password reset request.")

        raise HTTPException(
            status_code=500,
            detail="Unable to process your request."
        )

    except RuntimeError:
        db.rollback()
        logger.exception("Email delivery failed during password reset.")

        raise HTTPException(
            status_code=500,
            detail="Unable to send password reset instructions."
        )



@app.get("/reset-password", response_class=HTMLResponse)
def password_reset_page(token: str):
    return HTMLResponse(content=f"""
    <!DOCTYPE html>
    <html lang="en">
    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>Reset Password | SafeNetix</title>

        <style>
            * {{
                box-sizing: border-box;
            }}

            body {{
                margin: 0;
                min-height: 100vh;
                font-family: Arial, sans-serif;
                background: #101d38;
                display: flex;
                align-items: center;
                justify-content: center;
                padding: 20px;
            }}

            .card {{
                background: #ffffff;
                width: 100%;
                max-width: 440px;
                padding: 42px 35px;
                border-radius: 18px;
                box-shadow: 0 15px 45px rgba(0,0,0,0.25);
            }}

            .brand {{
                text-align: center;
                color: #14294d;
                font-size: 27px;
                font-weight: bold;
                margin-bottom: 35px;
                letter-spacing: 0.5px;
            }}

            .brand span {{
                color: #2878d0;
            }}

            h2 {{
                color: #172b4d;
                text-align: center;
                margin-bottom: 10px;
                font-size: 25px;
            }}

            .subtitle {{
                color: #718096;
                text-align: center;
                font-size: 14px;
                line-height: 1.6;
                margin-bottom: 30px;
            }}

            label {{
                display: block;
                color: #263957;
                font-size: 14px;
                font-weight: 600;
                margin-bottom: 8px;
            }}

            input {{
                width: 100%;
                padding: 13px 14px;
                border: 1px solid #dce3ed;
                border-radius: 9px;
                font-size: 15px;
                margin-bottom: 20px;
                outline: none;
            }}

            input:focus {{
                border-color: #2878d0;
                box-shadow: 0 0 0 3px rgba(40,120,208,0.12);
            }}

            button {{
                width: 100%;
                padding: 14px;
                border: none;
                border-radius: 9px;
                background: #1c4f91;
                color: white;
                font-size: 15px;
                font-weight: bold;
                cursor: pointer;
                margin-top: 5px;
            }}

            button:hover {{
                background: #163d72;
            }}

            button:disabled {{
                opacity: 0.65;
                cursor: not-allowed;
            }}

            #message {{
                text-align: center;
                font-size: 14px;
                margin-top: 20px;
                line-height: 1.5;
            }}

            .footer {{
                text-align: center;
                color: #8995a7;
                font-size: 12px;
                margin-top: 28px;
            }}

            @media (max-width: 480px) {{
                .card {{
                    padding: 32px 23px;
                }}
            }}
        </style>
    </head>

    <body>
        <div class="card">

            <div class="brand">Safe<span>Netix</span></div>

            <h2>Reset Your Password</h2>

            <p class="subtitle">
                Create a new password to securely access your
                SafeNetix parent account.
            </p>

            <form id="resetForm">

                <label for="newPassword">New Password</label>
                <input
                    type="password"
                    id="newPassword"
                    minlength="8"
                    maxlength="128"
                    placeholder="Enter new password"
                    required
                >

                <label for="confirmPassword">Confirm Password</label>
                <input
                    type="password"
                    id="confirmPassword"
                    placeholder="Confirm your new password"
                    required
                >

                <button type="submit" id="resetButton">
                    Reset Password
                </button>

            </form>

            <p id="message"></p>

            <div class="footer">
                © SafeNetix | Protecting What Matters
            </div>

        </div>

        <script>
            const token = "{token}";

            document.getElementById("resetForm")
            .addEventListener("submit", async function(event) {{
                event.preventDefault();

                const password =
                    document.getElementById("newPassword").value;

                const confirm =
                    document.getElementById("confirmPassword").value;

                const message =
                    document.getElementById("message");

                const button =
                    document.getElementById("resetButton");

                if (password !== confirm) {{
                    message.textContent = "Passwords do not match.";
                    message.style.color = "#d93025";
                    return;
                }}

                button.disabled = true;
                button.textContent = "Resetting...";
                message.textContent = "";

                try {{
                    const response = await fetch(
                        "/api/parents/reset-password/",
                        {{
                            method: "POST",
                            headers: {{
                                "Content-Type": "application/json"
                            }},
                            body: JSON.stringify({{
                                token: token,
                                new_password: password
                            }})
                        }}
                    );

                    const result = await response.json();

                    message.textContent =
                        result.message || result.detail;

                    if (response.ok) {{
                        message.style.color = "#16834a";
                        document.getElementById("resetForm").style.display = "none";
                    }} else {{
                        message.style.color = "#d93025";
                        button.disabled = false;
                        button.textContent = "Reset Password";
                    }}

                }} catch (error) {{
                    message.textContent =
                        "Unable to connect. Please try again.";
                    message.style.color = "#d93025";
                    button.disabled = false;
                    button.textContent = "Reset Password";
                }}
            }});
        </script>
    </body>
    </html>
    """)

@app.post("/api/parents/reset-password/")
def reset_password(
    data: PasswordResetConfirm,
    db: Session = Depends(get_db)
):
    try:
        # Hash the received token before database lookup.
        token_hash = hashlib.sha256(
            data.token.encode("utf-8")
        ).hexdigest()

        reset_record = db.query(PasswordResetToken).filter(
            PasswordResetToken.token_hash == token_hash
        ).first()

        if reset_record is None or reset_record.used_at is not None:
            raise HTTPException(
                status_code=400,
                detail="Invalid or expired password reset link."
            )

        now = datetime.now(timezone.utc)

        # Handle MySQL returning a timezone-naive datetime.
        expires_at = reset_record.expires_at

        if expires_at.tzinfo is None:
            expires_at = expires_at.replace(tzinfo=timezone.utc)

        if expires_at <= now:
            raise HTTPException(
                status_code=400,
                detail="Invalid or expired password reset link."
            )

        parent = db.query(ParentUser).filter(
            ParentUser.id == reset_record.parent_id
        ).first()

        if parent is None:
            raise HTTPException(
                status_code=400,
                detail="Invalid or expired password reset link."
            )

        # Update password using the existing Argon2 function.
        parent.hashed_password = hash_password(data.new_password)

        # Mark this token as used.
        reset_record.used_at = now

        # Invalidate all other outstanding reset tokens.
        db.query(PasswordResetToken).filter(
            PasswordResetToken.parent_id == parent.id,
            PasswordResetToken.id != reset_record.id,
            PasswordResetToken.used_at.is_(None)
        ).update(
            {"used_at": now},
            synchronize_session=False
        )

        db.commit()

        logger.info(
            "Parent password reset successful. Parent ID: %s",
            parent.id
        )

        return {
            "status": "success",
            "message": "Your password has been reset successfully."
        }

    except HTTPException:
        raise

    except SQLAlchemyError:
        db.rollback()
        logger.exception("Database error during password reset.")

        raise HTTPException(
            status_code=500,
            detail="Unable to reset password."
        )



@app.get(
    "/api/parents/me/",
    response_model=ParentResponse
)
def get_parent_profile(
    current_parent: ParentUser = Depends(get_current_parent)
):
    return current_parent

@app.patch("/api/parents/change-password/")
def change_parent_password(
    data: ChangePasswordRequest,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    try:
        # Verify current password
        if not verify_password(
            data.current_password,
            current_parent.hashed_password
        ):
            raise HTTPException(
                status_code=400,
                detail="Current password is incorrect."
            )

        # Prevent using the same password again
        if verify_password(
            data.new_password,
            current_parent.hashed_password
        ):
            raise HTTPException(
                status_code=400,
                detail="New password must be different from current password."
            )

        # Hash and save new password
        current_parent.hashed_password = hash_password(
            data.new_password
        )

        db.commit()

        logger.info(
            "Parent password changed successfully. Parent ID: %s",
            current_parent.id
        )

        return {
            "status": "success",
            "message": "Password updated successfully."
        }

    except HTTPException:
        raise

    except SQLAlchemyError:
        db.rollback()
        logger.exception("Database error while changing parent password.")
        raise HTTPException(
            status_code=500,
            detail="Unable to update password."
        )

@app.get("/api/parents/me/dashboard/")
def get_parent_dashboard(
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    total_children = db.query(ChildProfile).filter(
        ChildProfile.parent_id == current_parent.id
    ).count()

    total_communications = db.query(CommunicationRecord).join(
        ChildProfile,
        CommunicationRecord.child_id == ChildProfile.id
    ).filter(
        ChildProfile.parent_id == current_parent.id
    ).count()

    return {
        "parent_name": current_parent.full_name,
        "total_children": total_children,
        "total_communications": total_communications
    }

# ==========================================
# CHILD MANAGEMENT APIs
# ==========================================


@app.post(
    "/api/children/",
    status_code=status.HTTP_201_CREATED,
    response_model=ChildResponse
)
def create_child(
    data: ChildCreate,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    try:
        new_child = ChildProfile(
            parent_id=current_parent.id,
            child_name=data.child_name,
            age_range=data.age_range,
            platform=data.platform.strip().lower(),
            consent_granted=False,
            monitoring_active=False,
            media_capture_allowed=False
        )

        db.add(new_child)
        db.commit()
        db.refresh(new_child)

        logger.info(
            "Child profile created. Child ID: %s, Parent ID: %s",
            new_child.id,
            current_parent.id
        )

        return new_child

    except IntegrityError:
        db.rollback()

        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Unable to create child profile due to a database conflict."
        )

    except SQLAlchemyError:
        db.rollback()
        logger.exception("Database error while creating child.")

        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Unable to create child profile."
        )


@app.get(
    "/api/children/",
    response_model=list[ChildResponse]
)
def get_my_children(
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    children = db.query(ChildProfile).filter(
        ChildProfile.parent_id == current_parent.id
    ).order_by(ChildProfile.id.desc()).all()

    return children


# ==========================================
# GET SINGLE CHILD PROFILE
# ==========================================

@app.get(
    "/api/children/{child_id}/",
    response_model=ChildResponse
)
def get_child(
    child_id: int,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    child = db.query(ChildProfile).filter(
        ChildProfile.id == child_id,
        ChildProfile.parent_id == current_parent.id
    ).first()

    if child is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Child profile not found."
        )

    return child

@app.get(
    "/api/children/{child_id}/communications/",
    response_model=list[CommunicationResponse]
)
def get_child_communications(
    child_id: int,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    # Verify that the child belongs to the logged-in parent.
    child = db.query(ChildProfile).filter(
        ChildProfile.id == child_id,
        ChildProfile.parent_id == current_parent.id
    ).first()

    if child is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Child profile not found."
        )

    # Retrieve communication history for this child.
    communications = db.query(CommunicationRecord).filter(
        CommunicationRecord.child_id == child_id
    ).order_by(
        CommunicationRecord.captured_at.desc()
    ).all()

    return communications

@app.post(
    "/api/children/{child_id}/pairing-code/",
    response_model=PairingCodeResponse
)
def generate_child_pairing_code(
    child_id: int,
    db: Session = Depends(get_db),
    current_parent: ParentUser = Depends(get_current_parent)
):
    child = db.query(ChildProfile).filter(
        ChildProfile.id == child_id,
        ChildProfile.parent_id == current_parent.id
    ).first()

    if not child:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Child profile not found."
        )

    # Generate a new one-time pairing code.
    pairing_code = generate_pairing_code()

    child.pairing_code_hash = hash_pairing_code(pairing_code)
    child.pairing_code_expires_at = datetime.now(timezone.utc).replace(
        tzinfo=None
    ) + timedelta(minutes=10)

    # Reset failed attempts and temporary lock.
    child.pairing_code_attempts = 0
    child.pairing_locked_until = None

    db.commit()
    db.refresh(child)

    return PairingCodeResponse(
        child_id=child.id,
        pairing_code=pairing_code,
        expires_at=child.pairing_code_expires_at
    )

@app.post(
    "/api/devices/pair/",
    response_model=DevicePairResponse
)
def pair_child_device(
    data: DevicePairRequest,
    db: Session = Depends(get_db)
):
    try:
        # 1. Find child profile
        child = (
            db.query(ChildProfile)
            .filter(ChildProfile.id == data.child_id)
            .with_for_update()
            .first()
        )

        if child is None:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND,
                detail="Invalid child profile or pairing code."
            )

        now = datetime.now(timezone.utc).replace(tzinfo=None)

        # 2. Check temporary pairing lock
        if child.pairing_locked_until:
            if child.pairing_locked_until > now:
                raise HTTPException(
                    status_code=status.HTTP_429_TOO_MANY_REQUESTS,
                    detail="Too many failed attempts. Try again later."
                )

            # Lock expired; reset attempts
            child.pairing_locked_until = None
            child.pairing_code_attempts = 0

        # 3. Check whether a device is already linked
        if child.device_id:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="A device is already linked. Unlink it before pairing another device."
            )

        # 4. Check pairing code availability and expiry
        if (
            not child.pairing_code_hash
            or not child.pairing_code_expires_at
            or child.pairing_code_expires_at <= now
        ):
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Pairing code is invalid or expired. Generate a new code."
            )

        # 5. Verify pairing code
        if not verify_pairing_code(
            data.pairing_code,
            child.pairing_code_hash
        ):
            child.pairing_code_attempts += 1

            if child.pairing_code_attempts >= 5:
                child.pairing_locked_until = (
                    now + timedelta(minutes=15)
                )

            db.commit()

            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Invalid pairing code."
            )

        # 6. Generate long-lived device token
        device_token = generate_device_token()

        child.device_id = str(data.device_id)
        child.device_token_hash = hash_device_token(device_token)
        child.device_token_expires_at = None
        child.device_paired_at = now

        # 7. Invalidate one-time pairing code
        child.pairing_code_hash = None
        child.pairing_code_expires_at = None
        child.pairing_code_attempts = 0
        child.pairing_locked_until = None

        db.commit()
        db.refresh(child)

        logger.info(
            "Child device paired successfully. Child ID: %s",
            child.id
        )

        return DevicePairResponse(
            status="success",
            message="Device paired successfully.",
            child_id=child.id,
            device_id=child.device_id,
            device_token=device_token,
            expires_at=None
        )

    except HTTPException:
        raise

    except SQLAlchemyError:
        db.rollback()
        logger.exception("Database error during device pairing.")

        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Unable to pair device."
        )

@app.get(
    "/api/devices/children/{child_id}/",
    response_model=ChildDetailsResponse
)
def get_paired_child_details(
    child_id: int,
    current_device: ChildProfile = Depends(get_current_device),
    db: Session = Depends(get_db)
):
    # Verify that this authenticated device belongs to the requested child.
    if current_device.id != child_id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="This child is not paired with this device."
        )

    child = db.query(ChildProfile).filter(
        ChildProfile.id == child_id
    ).first()

    if child is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Child profile not found."
        )

    return ChildDetailsResponse(
        child_id=child.id,
        child_name=child.child_name,
        platform=child.platform,
        monitoring_active=child.monitoring_active
    )

@app.delete(
    "/api/children/{child_id}/device/",
    status_code=status.HTTP_204_NO_CONTENT
)
def unlink_child_device(
    child_id: int,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    # Verify child belongs to the authenticated parent.
    child = db.query(ChildProfile).filter(
        ChildProfile.id == child_id,
        ChildProfile.parent_id == current_parent.id
    ).first()

    if child is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Child profile not found."
        )

    try:
        # Revoke the existing device authentication token.
        child.device_token_hash = None
        child.device_token_expires_at = None

        # Remove device association.
        child.device_id = None
        child.device_paired_at = None

        # Invalidate any existing pairing code.
        child.pairing_code_hash = None
        child.pairing_code_expires_at = None
        child.pairing_code_attempts = 0
        child.pairing_locked_until = None

        db.commit()

        logger.info(
            "Child device unlinked. Child ID: %s, Parent ID: %s",
            child.id,
            current_parent.id
        )

        return None

    except SQLAlchemyError:
        db.rollback()
        logger.exception("Database error while unlinking child device.")

        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Unable to unlink child device."
        )


@app.get(
    "/api/alerts/",
    response_model=list[AlertResponse]
)
def get_parent_alerts(
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    alerts = (
        db.query(
            Alert.id.label("id"),
            CommunicationRecord.child_id.label("child_id"),
            ChildProfile.child_name.label("child_name"),
            CommunicationRecord.sender.label("sender"),
            CommunicationRecord.message_content.label("message_content"),
            CommunicationRecord.platform.label("platform"),
            CommunicationRecord.modality.label("modality"),
            CommunicationRecord.detected_language.label("detected_language"),
            CommunicationRecord.conversation_id.label("conversation_id"),
            CommunicationRecord.captured_at.label("captured_at"),

            RiskResult.id.label("risk_result_id"),
            RiskResult.risk_score.label("risk_score"),
            RiskResult.risk_category.label("risk_category"),
            RiskResult.classification.label("classification"),
            RiskResult.requires_context.label("requires_context"),
            RiskResult.explanation.label("explanation"),
            RiskResult.detected_indicators.label("detected_indicators"),
            RiskResult.analyzed_at.label("analyzed_at"),

            Alert.is_read.label("is_read"),
            Alert.is_reviewed.label("is_reviewed"),
            Alert.is_saved.label("is_saved"),
            Alert.created_at.label("created_at")
        )
        .join(
            RiskResult,
            Alert.risk_result_id == RiskResult.id
        )
        .join(
            CommunicationRecord,
            RiskResult.record_id == CommunicationRecord.id
        )
        .join(
            ChildProfile,
            CommunicationRecord.child_id == ChildProfile.id
        )
        .filter(
            ChildProfile.parent_id == current_parent.id
        )
        .order_by(
            Alert.created_at.desc()
        )
        .all()
    )

    return [
        dict(alert._mapping)
        for alert in alerts
    ]




@app.get(
    "/api/alerts/{alert_id}/",
    response_model=AlertDetailResponse
)
def get_alert_details(
    alert_id: int,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    alert = (
        db.query(
            Alert.id.label("id"),
            CommunicationRecord.child_id.label("child_id"),
            ChildProfile.child_name.label("child_name"),
            CommunicationRecord.sender.label("sender"),
            CommunicationRecord.message_content.label("message_content"),
            CommunicationRecord.platform.label("platform"),
            CommunicationRecord.modality.label("modality"),
            CommunicationRecord.detected_language.label("detected_language"),
            CommunicationRecord.conversation_id.label("conversation_id"),
            CommunicationRecord.captured_at.label("captured_at"),
            RiskResult.id.label("risk_result_id"),
            RiskResult.risk_score.label("risk_score"),
            RiskResult.risk_category.label("risk_category"),
            RiskResult.classification.label("classification"),
            RiskResult.requires_context.label("requires_context"),
            RiskResult.explanation.label("explanation"),
            RiskResult.detected_indicators.label("detected_indicators"),
            RiskResult.analyzed_at.label("analyzed_at"),
            Alert.is_read.label("is_read"),
            Alert.is_reviewed.label("is_reviewed"),
            Alert.is_saved.label("is_saved"),
            Alert.created_at.label("created_at")
        )
        .join(
            RiskResult,
            Alert.risk_result_id == RiskResult.id
        )
        .join(
            CommunicationRecord,
            RiskResult.record_id == CommunicationRecord.id
        )
        .join(
            ChildProfile,
            CommunicationRecord.child_id == ChildProfile.id
        )
        .filter(
            Alert.id == alert_id,
            ChildProfile.parent_id == current_parent.id
        )
        .first()
    )

    if alert is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Alert not found."
        )

    context = []

    if alert.conversation_id:
        messages = (
            db.query(CommunicationRecord)
            .filter(
                CommunicationRecord.child_id == alert.child_id,
                CommunicationRecord.conversation_id == alert.conversation_id
            )
            .order_by(
                CommunicationRecord.captured_at.asc(),
                CommunicationRecord.id.asc()
            )
            .all()
        )

        context = [
            {
                "sender": message.sender,
                "text": message.message_content
            }
            for message in messages
        ]

    else:
        context = [
            {
                "sender": alert.sender,
                "text": alert.message_content
            }
        ]

    response = dict(alert._mapping)
    response["context"] = context

    return response




@app.patch(
    "/api/alerts/{alert_id}/",
    response_model=AlertResponse
)
def update_alert_status(
    alert_id: int,
    alert_data: AlertUpdate,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    alert = (
        db.query(Alert)
        .join(
            RiskResult,
            Alert.risk_result_id == RiskResult.id
        )
        .join(
            CommunicationRecord,
            RiskResult.record_id == CommunicationRecord.id
        )
        .join(
            ChildProfile,
            CommunicationRecord.child_id == ChildProfile.id
        )
        .filter(
            Alert.id == alert_id,
            ChildProfile.parent_id == current_parent.id
        )
        .first()
    )

    if alert is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Alert not found."
        )

    update_data = alert_data.model_dump(exclude_unset=True)

    for field, value in update_data.items():
        setattr(alert, field, value)

    try:
        db.commit()
        db.refresh(alert)

    except SQLAlchemyError:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Unable to update alert."
        )

    
    result = (
        db.query(
            Alert.id.label("id"),
            CommunicationRecord.child_id.label("child_id"),
            ChildProfile.child_name.label("child_name"),
            CommunicationRecord.sender.label("sender"),
            CommunicationRecord.message_content.label("message_content"),
            CommunicationRecord.platform.label("platform"),
            CommunicationRecord.modality.label("modality"),
            CommunicationRecord.detected_language.label("detected_language"),
            CommunicationRecord.conversation_id.label("conversation_id"),
            CommunicationRecord.captured_at.label("captured_at"),

            RiskResult.id.label("risk_result_id"),
            RiskResult.risk_score.label("risk_score"),
            RiskResult.risk_category.label("risk_category"),
            RiskResult.classification.label("classification"),
            RiskResult.requires_context.label("requires_context"),
            RiskResult.explanation.label("explanation"),
            RiskResult.detected_indicators.label("detected_indicators"),
            RiskResult.analyzed_at.label("analyzed_at"),

            Alert.is_read.label("is_read"),
            Alert.is_reviewed.label("is_reviewed"),
            Alert.is_saved.label("is_saved"),
            Alert.created_at.label("created_at")
        )
        .join(
            RiskResult,
            Alert.risk_result_id == RiskResult.id
        )
        .join(
            CommunicationRecord,
            RiskResult.record_id == CommunicationRecord.id
        )
        .join(
            ChildProfile,
            CommunicationRecord.child_id == ChildProfile.id
        )
        .filter(
            Alert.id == alert_id,
            ChildProfile.parent_id == current_parent.id
        )
        .first()
    )

    return dict(result._mapping)


# ==========================================
# UPDATE CHILD PROFILE
# ==========================================


@app.put(
    "/api/children/{child_id}/",
    response_model=ChildResponse
)
def update_child(
    child_id: int,
    data: ChildUpdate,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    child = db.query(ChildProfile).filter(
        ChildProfile.id == child_id,
        ChildProfile.parent_id == current_parent.id
    ).first()

    if child is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Child profile not found."
        )

    try:
        child.child_name = data.child_name
        child.age_range = data.age_range
        child.platform = data.platform.strip().lower()

        db.commit()
        db.refresh(child)

        logger.info(
            "Child profile updated. Child ID: %s, Parent ID: %s",
            child.id,
            current_parent.id
        )

        return child

    except IntegrityError:
        db.rollback()

        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Unable to update child profile due to a database conflict."
        )

    except SQLAlchemyError:
        db.rollback()
        logger.exception("Database error while updating child.")

        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Unable to update child profile."
        )



@app.delete(
    "/api/children/{child_id}/",
    status_code=status.HTTP_204_NO_CONTENT
)
def delete_child(
    child_id: int,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    # Verify that this child belongs to the logged-in parent
    child = db.query(ChildProfile).filter(
        ChildProfile.id == child_id,
        ChildProfile.parent_id == current_parent.id
    ).first()

    if child is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Child profile not found."
        )

    # Protect existing communication history
    existing_records = db.query(CommunicationRecord).filter(
        CommunicationRecord.child_id == child_id
    ).first()

    if existing_records:
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail=(
                "Cannot delete this child because communication "
                "records exist. Protect the existing history."
            )
        )

    try:
        db.delete(child)
        db.commit()

        logger.info(
            "Child profile deleted. Child ID: %s, Parent ID: %s",
            child_id,
            current_parent.id
        )

        return None

    except SQLAlchemyError:
        db.rollback()
        logger.exception("Database error while deleting child.")

        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Unable to delete child profile."
        )

@app.get(
    "/api/children/{child_id}/consent/",
    response_model=ChildConsentResponse
)
def get_child_consent(
    child_id: int,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    child = db.query(ChildProfile).filter(
        ChildProfile.id == child_id,
        ChildProfile.parent_id == current_parent.id
    ).first()

    if child is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Child profile not found."
        )

    return child


@app.patch(
    "/api/children/{child_id}/consent/",
    response_model=ChildConsentResponse
)
def update_child_consent(
    child_id: int,
    data: ChildConsentUpdate,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    child = db.query(ChildProfile).filter(
        ChildProfile.id == child_id,
        ChildProfile.parent_id == current_parent.id
    ).first()

    if child is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Child profile not found."
        )

    try:
        child.consent_granted = data.consent_granted

        if data.consent_granted:
            child.consent_at = datetime.now(timezone.utc).replace(tzinfo=None)
            child.media_capture_allowed = data.media_capture_allowed
        else:
            child.consent_at = None
            child.media_capture_allowed = False
            child.monitoring_active = False

        db.commit()
        db.refresh(child)

        return child

    except SQLAlchemyError:
        db.rollback()
        logger.exception("Error updating child consent.")

        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Unable to update child consent."
        )


@app.patch(
    "/api/children/{child_id}/monitoring/",
    response_model=ChildConsentResponse
)
def update_child_monitoring(
    child_id: int,
    data: ChildMonitoringUpdate,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    child = db.query(ChildProfile).filter(
        ChildProfile.id == child_id,
        ChildProfile.parent_id == current_parent.id
    ).first()

    if child is None:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Child profile not found."
        )

    if data.monitoring_active and not child.consent_granted:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Child consent is required before enabling monitoring."
        )

    try:
        child.monitoring_active = data.monitoring_active

        db.commit()
        db.refresh(child)

        return child

    except SQLAlchemyError:
        db.rollback()
        logger.exception("Error updating child monitoring.")

        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Unable to update monitoring status."
        )

@app.patch(
    "/api/parents/me/",
    response_model=ParentResponse
)
def update_parent_profile(
    data: ParentUpdate,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    try:
        # Update name only when provided
        if data.full_name is not None:
            current_parent.full_name = data.full_name

        # Update email only when provided
        if data.email is not None:
            existing_parent = db.query(ParentUser).filter(
                ParentUser.email == data.email,
                ParentUser.id != current_parent.id
            ).first()

            if existing_parent:
                raise HTTPException(
                    status_code=status.HTTP_409_CONFLICT,
                    detail="This email address is already registered."
                )

            current_parent.email = data.email

        db.commit()
        db.refresh(current_parent)

        logger.info(
            "Parent profile updated. Parent ID: %s",
            current_parent.id
        )

        return current_parent

    except HTTPException:
        db.rollback()
        raise

    except IntegrityError:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="This email address is already registered."
        )

    except SQLAlchemyError:
        db.rollback()
        logger.exception("Database error while updating parent profile.")

        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Unable to update parent profile."
        )

    
from datetime import datetime, timezone


@app.get(
    "/api/parents/me/consent/",
    response_model=ConsentResponse
)
def get_my_consent(
    current_parent: ParentUser = Depends(get_current_parent)
):
    return current_parent


@app.patch(
    "/api/parents/me/consent/",
    response_model=ConsentResponse
)
def update_my_consent(
    data: ConsentUpdate,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    try:
        current_parent.consent_accepted = data.consent_accepted

        if data.consent_accepted:
            current_parent.consent_at = datetime.now(timezone.utc)
        else:
            current_parent.consent_at = None
            db.query(ChildProfile).filter(
                ChildProfile.parent_id == current_parent.id
            ).update(
                {"monitoring_active": False},
                synchronize_session=False
            )

        db.commit()
        db.refresh(current_parent)

        logger.info(
            "Parent consent updated. Parent ID: %s, Accepted: %s",
            current_parent.id,
            current_parent.consent_accepted
        )

        return current_parent

    except SQLAlchemyError:
        db.rollback()
        logger.exception("Database error while updating parent consent.")

        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Unable to update consent."
        )

@app.get(
    "/api/preferences/",
    response_model=ParentPreferencesResponse
)
def get_parent_preferences(
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    preferences = db.query(ParentPreference).filter(
        ParentPreference.parent_id == current_parent.id
    ).first()

    if preferences is None:
        preferences = ParentPreference(
            parent_id=current_parent.id
        )
        db.add(preferences)
        db.commit()
        db.refresh(preferences)

    return preferences


@app.patch(
    "/api/preferences/",
    response_model=ParentPreferencesResponse
)
def update_parent_preferences(
    preferences_data: ParentPreferencesUpdate,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    try:
        preferences = db.query(ParentPreference).filter(
            ParentPreference.parent_id == current_parent.id
        ).first()

        if preferences is None:
            preferences = ParentPreference(
                parent_id=current_parent.id
            )
            db.add(preferences)
            db.flush()

        update_data = preferences_data.model_dump(exclude_unset=True)

        for field, value in update_data.items():
            setattr(preferences, field, value)

        db.commit()
        db.refresh(preferences)

        return preferences

    except SQLAlchemyError:
        db.rollback()
        logging.exception("Database error while updating parent preferences.")
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Unable to update preferences."
        )


@app.post("/api/parent-devices/register/")
def register_parent_device(
    data: ParentDeviceRegister,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    # Generate SHA-256 hash of the FCM token
    token_hash = hashlib.sha256(
        data.fcm_token.encode("utf-8")
    ).hexdigest()

    # Check whether this device is already registered
    device = db.query(ParentDevice).filter(
        ParentDevice.device_id == str(data.device_id)
    ).first()

    if device:
        # Prevent another parent from taking over this device
        if device.parent_id != current_parent.id:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="This device is already registered to another parent."
            )
        # Prevent using an FCM token already assigned to another device
        existing_token = db.query(ParentDevice).filter(
            ParentDevice.fcm_token_hash == token_hash,
            ParentDevice.id != device.id
        ).first()

        if existing_token:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="This FCM token is already registered to another device."
            )        

        # Update existing device registration
        device.fcm_token = data.fcm_token
        device.fcm_token_hash = token_hash
        device.platform = data.platform
        device.is_active = True

    else:
        # Prevent duplicate FCM token registration
        existing_token = db.query(ParentDevice).filter(
            ParentDevice.fcm_token_hash == token_hash
        ).first()

        if existing_token:
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="This FCM token is already registered."
            )

        device = ParentDevice(
            parent_id=current_parent.id,
            device_id=str(data.device_id),
            fcm_token=data.fcm_token,
            fcm_token_hash=token_hash,
            platform=data.platform,
            is_active=True
        )

        db.add(device)

    try:
        db.commit()
        db.refresh(device)

    except IntegrityError:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_409_CONFLICT,
            detail="Device or FCM token is already registered."
        )

    return {
        "status": "success",
        "message": "Parent device registered successfully.",
        "device_id": device.device_id,
        "platform": device.platform,
        "is_active": device.is_active
    }


@app.get(
    "/api/parent-devices/",
    response_model=list[ParentDeviceResponse]
)
def get_parent_devices(
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    devices = db.query(ParentDevice).filter(
        ParentDevice.parent_id == current_parent.id
    ).order_by(
        ParentDevice.created_at.desc()
    ).all()

    return devices



@app.delete("/api/parent-devices/{device_id}/")
def deactivate_parent_device(
    device_id: str,
    current_parent: ParentUser = Depends(get_current_parent),
    db: Session = Depends(get_db)
):
    device = db.query(ParentDevice).filter(
        ParentDevice.device_id == device_id,
        ParentDevice.parent_id == current_parent.id
    ).first()

    if not device:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail="Device not found."
        )

    if not device.is_active:
        return {
            "status": "success",
            "message": "Device is already inactive."
        }

    device.is_active = False

    db.commit()

    return {
        "status": "success",
        "message": "Device deactivated successfully.",
        "device_id": device.device_id,
        "is_active": device.is_active
    }
