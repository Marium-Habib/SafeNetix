from sqlalchemy import (
    Column,
    Integer,
    String,
    Text,
    DateTime,
    ForeignKey,
    Float,
    Boolean,
    JSON,
    Time,
    UniqueConstraint,
    text,
)
from sqlalchemy.sql import func
from datetime import time
from app.database import Base

class LoginRateLimit(Base):
    __tablename__ = "login_rate_limits"

    id = Column(Integer, primary_key=True, autoincrement=True)

    key_hash = Column(
        String(64),
        unique=True,
        nullable=False
    )

    attempts = Column(
        Integer,
        nullable=False,
        default=0,
        server_default=text("0")
    )

    window_started_at = Column(
        DateTime(timezone=True),
        nullable=False
    )

    blocked_until = Column(
        DateTime(timezone=True),
        nullable=True
    )

    created_at = Column(
        DateTime(timezone=True),
        server_default=func.now()
    )

    updated_at = Column(
        DateTime(timezone=True),
        server_default=func.now(),
        onupdate=func.now()
    )
class ParentUser(Base):
    __tablename__ = "parents"

    id = Column(Integer, primary_key=True, index=True, autoincrement=True)
    full_name = Column(String(150), nullable=False)
    email = Column(String(255), unique=True, index=True, nullable=False)
    hashed_password = Column(String(255), nullable=False)

    consent_accepted = Column(Boolean, nullable=False, default=False)
    consent_at = Column(DateTime(timezone=True), nullable=True)

    created_at = Column(DateTime(timezone=True), server_default=func.now())


class ChildProfile(Base):
    __tablename__ = "child_profiles"

    id = Column(Integer, primary_key=True, index=True, autoincrement=True)
    parent_id = Column(Integer, ForeignKey("parents.id"), nullable=False)

    child_name = Column(String(100), nullable=False)
    device_id = Column(String(255), unique=True, nullable=True)

    age_range = Column(String(20), nullable=True)
    platform = Column(String(50), nullable=False, default="roblox",
                       server_default="roblox")

    # Per-child consent and monitoring controls
    consent_granted = Column(Boolean, nullable=False, default=False,
                             server_default=text("0"))
    consent_at = Column(DateTime(timezone=True), nullable=True)

    monitoring_active = Column(Boolean, nullable=False, default=False,
                               server_default=text("0"))
    media_capture_allowed = Column(Boolean, nullable=False, default=False,
                                   server_default=text("0"))

    # Store only a hash of the temporary pairing code
    
    # Temporary pairing code security
    pairing_code_hash = Column(String(255), nullable=True)
    pairing_code_expires_at = Column(DateTime(timezone=True), nullable=True)
    pairing_code_attempts = Column(
        Integer, nullable=False, default=0, server_default=text("0")
    )
    pairing_locked_until = Column(DateTime(timezone=True), nullable=True)

    # Child device authentication
    device_token_hash = Column(String(64), nullable=True)
    device_token_expires_at = Column(DateTime(timezone=True), nullable=True)
    device_paired_at = Column(DateTime(timezone=True), nullable=True)

    created_at = Column(DateTime(timezone=True), server_default=func.now())


class CommunicationRecord(Base):
    __tablename__ = "communication_records"

    id = Column(Integer, primary_key=True, index=True, autoincrement=True)
    child_id = Column(Integer, ForeignKey("child_profiles.id"), nullable=False)

    sender = Column(String(100), nullable=True)
    message_content = Column(Text, nullable=False)
    platform = Column(String(50), nullable=False)

    # Communication metadata
    modality = Column(String(20), nullable=False, default="text",
                      server_default="text")
    detected_language = Column(String(30), nullable=True)
    conversation_id = Column(String(100), nullable=True)

    analysis_status = Column(
        String(20),
        nullable=False,
        default="not_applicable",
        server_default="not_applicable"
    )

    captured_at = Column(DateTime(timezone=True), server_default=func.now())


class RiskResult(Base):
    __tablename__ = "risk_results"

    id = Column(Integer, primary_key=True, index=True, autoincrement=True)
    record_id = Column(Integer, ForeignKey("communication_records.id"),
                       nullable=False)

    risk_score = Column(Float, nullable=False)
    risk_category = Column(String(50), nullable=False)
    classification = Column(String(50), nullable=True)
    requires_context = Column(Boolean, nullable=False, default=False)

    # AI analysis details
    explanation = Column(Text, nullable=True)
    detected_indicators = Column(JSON, nullable=True)

    analyzed_at = Column(DateTime(timezone=True), server_default=func.now())


class Alert(Base):
    __tablename__ = "alerts"

    id = Column(Integer, primary_key=True, index=True, autoincrement=True)
    risk_result_id = Column(Integer, ForeignKey("risk_results.id"),
                            unique=True, nullable=False)

    is_read = Column(Boolean, nullable=False, default=False,
                     server_default=text("0"))
    is_reviewed = Column(Boolean, nullable=False, default=False,
                         server_default=text("0"))
    is_saved = Column(Boolean, nullable=False, default=False,
                       server_default=text("0"))

    created_at = Column(DateTime(timezone=True), server_default=func.now())


class ParentPreference(Base):
    __tablename__ = "parent_preferences"

    id = Column(Integer, primary_key=True, index=True, autoincrement=True)

    parent_id = Column(
        Integer,
        ForeignKey("parents.id"),
        unique=True,
        nullable=False
    )

    # Parent timezone (IANA timezone identifier)
    timezone = Column(
        String(64),
        nullable=False,
        default="Asia/Karachi",
        server_default="Asia/Karachi"
    )

    # Notification preferences
    notify_potential_concerns = Column(Boolean, nullable=False, default=True)
    notify_review_reminders = Column(Boolean, nullable=False, default=True)
    notify_privacy_changes = Column(Boolean, nullable=False, default=True)
    notify_product_updates = Column(Boolean, nullable=False, default=False)

    # Quiet hours
    quiet_hours_enabled = Column(Boolean, nullable=False, default=False)
    quiet_hours_start = Column(Time, nullable=False, default=time(22, 0))
    quiet_hours_end = Column(Time, nullable=False, default=time(7, 0))

    # Privacy controls
    privacy_safety_alerts = Column(Boolean, nullable=False, default=True)
    privacy_multilingual_analysis = Column(Boolean, nullable=False, default=True)
    privacy_review_reminders = Column(Boolean, nullable=False, default=True)
    privacy_activity_summaries = Column(Boolean, nullable=False, default=False)

    # Alert display preferences
    alert_display_compact = Column(Boolean, nullable=False, default=False)
    alert_display_show_risk = Column(Boolean, nullable=False, default=True)
    alert_display_show_language = Column(Boolean, nullable=False, default=True)
    alert_display_show_source = Column(Boolean, nullable=False, default=True)
    alert_display_show_why = Column(Boolean, nullable=False, default=True)

    created_at = Column(DateTime(timezone=True), server_default=func.now())
    updated_at = Column(
        DateTime(timezone=True),
        server_default=func.now(),
        onupdate=func.now()
    )


class ParentDevice(Base):
    __tablename__ = "parent_devices"

    id = Column(Integer, primary_key=True, index=True, autoincrement=True)

    parent_id = Column(
        Integer,
        ForeignKey("parents.id"),
        nullable=False
    )

    device_id = Column(String(255), unique=True, nullable=False)

    fcm_token = Column(Text, nullable=False)
    fcm_token_hash = Column(String(64), unique=True, nullable=False)

    platform = Column(
        String(30),
        nullable=False,
        default="android",
        server_default="android"
    )

    is_active = Column(
        Boolean,
        nullable=False,
        default=True,
        server_default=text("1")
    )

    created_at = Column(DateTime(timezone=True), server_default=func.now())

    updated_at = Column(
        DateTime(timezone=True),
        server_default=func.now(),
        onupdate=func.now()
    )


class Notification(Base):
    __tablename__ = "notifications"

    id = Column(Integer, primary_key=True, index=True, autoincrement=True)

    parent_id = Column(
        Integer,
        ForeignKey("parents.id"),
        nullable=False
    )

    alert_id = Column(
        Integer,
        ForeignKey("alerts.id"),
        nullable=True
    )

    notification_type = Column(String(50), nullable=False)

    title = Column(String(255), nullable=False)

    body = Column(Text, nullable=False)

    status = Column(
        String(30),
        nullable=False,
        default="pending",
        server_default="pending"
    )

    attempt_count = Column(
        Integer,
        nullable=False,
        default=0,
        server_default="0"
    )

    next_attempt_at = Column(
        DateTime(timezone=True),
        nullable=True
    )

    locked_at = Column(
        DateTime(timezone=True),
        nullable=True
    )

    lock_token = Column(
        String(64),
        nullable=True
    )

    dedupe_key = Column(String(255), unique=True, nullable=True)

    payload = Column(JSON, nullable=True)

    scheduled_at = Column(DateTime(timezone=True), nullable=True)

    sent_at = Column(DateTime(timezone=True), nullable=True)

    failure_reason = Column(Text, nullable=True)

    created_at = Column(DateTime(timezone=True), server_default=func.now())


class PasswordResetToken(Base):
    __tablename__ = "password_reset_tokens"

    id = Column(Integer, primary_key=True, index=True, autoincrement=True)

    parent_id = Column(
        Integer,
        ForeignKey("parents.id"),
        nullable=False
    )

    token_hash = Column(
        String(64),
        unique=True,
        nullable=False,
        index=True
    )

    expires_at = Column(DateTime(timezone=True), nullable=False)

    used_at = Column(DateTime(timezone=True), nullable=True)

    created_at = Column(
        DateTime(timezone=True),
        server_default=func.now()
    )
