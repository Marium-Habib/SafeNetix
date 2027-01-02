from pydantic import BaseModel, EmailStr, Field, ConfigDict, model_validator, UUID4
from datetime import datetime, time
from typing import Literal
from uuid import UUID
from zoneinfo import ZoneInfo, ZoneInfoNotFoundError
import re


# ==========================================
# COMMUNICATION SCHEMAS
# ==========================================

class CommunicationCreate(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    child_id: int = Field(gt=0)
    sender: str = Field(min_length=1, max_length=100)
    message_content: str = Field(min_length=1, max_length=5000)
    platform: str = Field(min_length=1, max_length=50)
    modality: Literal["text", "voice", "video"] = "text"
    conversation_id: str | None = Field(default=None, max_length=100)


class CommunicationResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    child_id: int
    sender: str | None = None
    message_content: str
    platform: str
    modality: str
    detected_language: str | None = None
    conversation_id: str | None = None
    captured_at: datetime


# ==========================================
# PARENT AUTHENTICATION SCHEMAS
# ==========================================

class ParentRegister(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    email: EmailStr
    password: str = Field(min_length=8, max_length=128)
    full_name: str = Field(min_length=2, max_length=150)
    consent_accepted: bool


class ParentLogin(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    email: EmailStr
    password: str = Field(min_length=8, max_length=128)


class ParentResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    full_name: str
    email: EmailStr
    consent_accepted: bool


class TokenResponse(BaseModel):
    access_token: str
    token_type: str = "bearer"


class ParentAuthResponse(BaseModel):
    status: str
    message: str
    parent: ParentResponse
    access_token: str
    token_type: str = "bearer"


# ==========================================
# PARENT DEVICE / FCM SCHEMAS
# ==========================================

class ParentDeviceRegister(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    device_id: UUID4
    fcm_token: str = Field(min_length=1, max_length=4096)
    platform: str = Field(default="android", min_length=1, max_length=30)


class ParentDeviceResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    device_id: str
    platform: str
    is_active: bool
    created_at: datetime
    updated_at: datetime | None = None


# ==========================================
# CHILD PROFILE SCHEMAS
# ==========================================

class ChildCreate(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    child_name: str = Field(min_length=1, max_length=100)
    age_range: Literal["under-10", "10-12", "13-15", "16-17"]
    platform: str = Field(default="roblox", min_length=1, max_length=50)


class ChildUpdate(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    child_name: str = Field(min_length=1, max_length=100)
    age_range: Literal["under-10", "10-12", "13-15", "16-17"]
    platform: str = Field(default="roblox", min_length=1, max_length=50)


class ChildResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    parent_id: int
    child_name: str
    device_id: str | None = None
    age_range: str | None = None
    platform: str
    consent_granted: bool
    consent_at: datetime | None = None
    monitoring_active: bool
    media_capture_allowed: bool


class ChildConsentUpdate(BaseModel):
    consent_granted: bool
    media_capture_allowed: bool = False


class ChildMonitoringUpdate(BaseModel):
    monitoring_active: bool

class ChildConsentResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    consent_granted: bool
    consent_at: datetime | None = None
    monitoring_active: bool
    media_capture_allowed: bool

# ==========================================
# PARENT PROFILE SCHEMAS
# ==========================================

class ParentUpdate(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    full_name: str | None = Field(
        default=None,
        min_length=2,
        max_length=150
    )

    email: EmailStr | None = None

    @model_validator(mode="after")
    def validate_update(self):
        if self.full_name is None and self.email is None:
            raise ValueError(
                "At least one field (full_name or email) must be provided."
            )
        return self


# ==========================================
# PARENT CONSENT SCHEMAS
# ==========================================

class ConsentResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    consent_accepted: bool
    consent_at: datetime | None


class ConsentUpdate(BaseModel):
    consent_accepted: bool


# ==========================================
# ALERT SCHEMAS
# ==========================================

class AlertUpdate(BaseModel):
    is_read: bool | None = None
    is_reviewed: bool | None = None
    is_saved: bool | None = None

    @model_validator(mode="after")
    def validate_at_least_one_field(self):
        provided_fields = self.model_fields_set

        if not provided_fields or any(getattr(self, field) is None for field in provided_fields):
            raise ValueError("At least one non-null field must be provided.")
        return self


class AlertResponse(BaseModel):
    id: int
    child_id: int
    child_name: str
    sender: str | None = None
    message_content: str
    platform: str
    modality: str
    detected_language: str | None = None
    conversation_id: str | None = None
    captured_at: datetime

    risk_result_id: int
    risk_score: float
    risk_category: str
    classification: str | None = None
    requires_context: bool = False
    explanation: str | None = None
    detected_indicators: list[str] | None = None
    analyzed_at: datetime

    is_read: bool
    is_reviewed: bool
    is_saved: bool
    created_at: datetime | None = None


class ChatLineResponse(BaseModel):
    sender: str | None = None
    text: str


class AlertDetailResponse(AlertResponse):
    context: list[ChatLineResponse] = []



# ==========================================
# DEVICE PAIRING SCHEMAS
# ==========================================

class PairingCodeResponse(BaseModel):
    child_id: int
    pairing_code: str
    expires_at: datetime


class DevicePairRequest(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True)

    child_id: int = Field(gt=0)
    pairing_code: str = Field(
        min_length=8,
        max_length=8,
        pattern=r"^[0-9]{8}$"
    )
    device_id: UUID4


class DevicePairResponse(BaseModel):
    status: str
    message: str
    child_id: int
    device_id: str
    device_token: str
    token_type: str = "bearer"
    expires_at: datetime | None = None

class ChildDetailsResponse(BaseModel):
    child_id: int
    child_name: str
    platform: str
    monitoring_active: bool

class ParentPreferencesResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    timezone: str
    notify_potential_concerns: bool
    notify_review_reminders: bool
    notify_privacy_changes: bool
    notify_product_updates: bool

    quiet_hours_enabled: bool
    quiet_hours_start: time
    quiet_hours_end: time

    privacy_safety_alerts: bool
    privacy_multilingual_analysis: bool
    privacy_review_reminders: bool
    privacy_activity_summaries: bool

    # Alert display preferences
    alert_display_compact: bool
    alert_display_show_risk: bool
    alert_display_show_language: bool
    alert_display_show_source: bool
    alert_display_show_why: bool


class ParentPreferencesUpdate(BaseModel):
    timezone: str | None = None
    notify_potential_concerns: bool | None = None
    notify_review_reminders: bool | None = None
    notify_privacy_changes: bool | None = None
    notify_product_updates: bool | None = None

    quiet_hours_enabled: bool | None = None
    quiet_hours_start: time | None = None
    quiet_hours_end: time | None = None

    privacy_safety_alerts: bool | None = None
    privacy_multilingual_analysis: bool | None = None
    privacy_review_reminders: bool | None = None
    privacy_activity_summaries: bool | None = None

    # Alert display preferences
    alert_display_compact: bool | None = None
    alert_display_show_risk: bool | None = None
    alert_display_show_language: bool | None = None
    alert_display_show_source: bool | None = None
    alert_display_show_why: bool | None = None
    @model_validator(mode="after")
    def validate_at_least_one_field(self):
        provided_fields = self.model_fields_set

        if not provided_fields or any(
            getattr(self, field) is None for field in provided_fields
        ):
            raise ValueError("At least one non-null field must be provided.")
        if self.quiet_hours_enabled is True:
            if self.quiet_hours_start is None or self.quiet_hours_end is None:
                raise ValueError(
                    "Quiet hours start and end times are required when quiet hours are enabled."
                )
        if (
            self.quiet_hours_enabled is True
            and self.quiet_hours_start == self.quiet_hours_end
        ):
            raise ValueError(
                "Quiet hours start and end times must be different."
            )
        if self.timezone is not None:
            if not re.fullmatch(
                r"[A-Za-z0-9._+-]+(?:/[A-Za-z0-9._+-]+)*",
                self.timezone
            ):
                raise ValueError("Invalid timezone format.")

            try:
                ZoneInfo(self.timezone)
            except (ZoneInfoNotFoundError, ValueError):
                raise ValueError("Invalid or unsupported timezone.")
        return self

    
class PasswordResetRequest(BaseModel):
    email: EmailStr


class PasswordResetConfirm(BaseModel):
    token: str = Field(min_length=32, max_length=256)
    new_password: str = Field(min_length=8, max_length=128)

class ChangePasswordRequest(BaseModel):
    current_password: str = Field(min_length=1, max_length=128)
    new_password: str = Field(min_length=8, max_length=128)