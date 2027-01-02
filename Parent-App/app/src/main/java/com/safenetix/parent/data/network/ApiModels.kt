
package com.safenetix.parent.data.network

import com.google.gson.annotations.SerializedName

data class ParentRegisterRequest(
    val email: String,
    val password: String,
    @SerializedName("full_name")
    val fullName: String,
    @SerializedName("consent_accepted")
    val consentAccepted: Boolean
)

data class ParentLoginRequest(
    val email: String,
    val password: String
)

data class ParentResponse(
    val id: Int,
    @SerializedName("full_name")
    val fullName: String,
    val email: String,
    @SerializedName("consent_accepted")
    val consentAccepted: Boolean
)

data class ParentProfileUpdateRequest(
    @SerializedName("full_name")
    val fullName: String,
    val email: String
)
data class ParentAuthResponse(
    val status: String,
    val message: String,
    val parent: ParentResponse,
    @SerializedName("access_token")
    val accessToken: String,
    @SerializedName("token_type")
    val tokenType: String
)
data class ChildCreateRequest(
    @SerializedName("child_name")
    val childName: String,

    @SerializedName("age_range")
    val ageRange: String,

    val platform: String = "roblox"
)

data class ChildResponse(
    val id: Int,

    @SerializedName("parent_id")
    val parentId: Int,

    @SerializedName("child_name")
    val childName: String,

    @SerializedName("device_id")
    val deviceId: String?,

    @SerializedName("age_range")
    val ageRange: String?,

    val platform: String,

    @SerializedName("consent_granted")
    val consentGranted: Boolean,

    @SerializedName("consent_at")
    val consentAt: String?,

    @SerializedName("monitoring_active")
    val monitoringActive: Boolean,

    @SerializedName("media_capture_allowed")
    val mediaCaptureAllowed: Boolean
)
data class ChildConsentRequest(
    @SerializedName("consent_granted")
    val consentGranted: Boolean,

    @SerializedName("media_capture_allowed")
    val mediaCaptureAllowed: Boolean
)

data class ChildMonitoringRequest(
    @SerializedName("monitoring_active")
    val monitoringActive: Boolean
)
data class ChildConsentResponse(
    @SerializedName("consent_granted")
    val consentGranted: Boolean,

    @SerializedName("consent_at")
    val consentAt: String?,

    @SerializedName("monitoring_active")
    val monitoringActive: Boolean,

    @SerializedName("media_capture_allowed")
    val mediaCaptureAllowed: Boolean
)

data class ParentAlertResponse(
    val id: Int,

    @SerializedName("child_id")
    val childId: Int,

    @SerializedName("child_name")
    val childName: String,

    val sender: String,

    @SerializedName("message_content")
    val messageContent: String,

    val platform: String,
    val modality: String,

    @SerializedName("detected_language")
    val detectedLanguage: String?,

    @SerializedName("conversation_id")
    val conversationId: String?,

    @SerializedName("captured_at")
    val capturedAt: String?,

    @SerializedName("risk_result_id")
    val riskResultId: Int?,

    @SerializedName("risk_score")
    val riskScore: Int,

    @SerializedName("risk_category")
    val riskCategory: String,

    val explanation: String?,

    @SerializedName("detected_indicators")
    val detectedIndicators: List<String>?,

    @SerializedName("analyzed_at")
    val analyzedAt: String?,

    @SerializedName("is_read")
    val isRead: Boolean,

    @SerializedName("is_reviewed")
    val isReviewed: Boolean,

    @SerializedName("is_saved")
    val isSaved: Boolean,

    @SerializedName("created_at")
    val createdAt: String?,

    val context: List<AlertContextItem>? = null
)

data class AlertContextItem(
    val sender: String,
    val text: String
)
data class AlertStatusUpdateRequest(
    @SerializedName("is_read")
    val isRead: Boolean? = null,

    @SerializedName("is_reviewed")
    val isReviewed: Boolean? = null,

    @SerializedName("is_saved")
    val isSaved: Boolean? = null
)
data class ParentDeviceRegisterRequest(
    @SerializedName("device_id")
    val deviceId: String,

    @SerializedName("fcm_token")
    val fcmToken: String,

    val platform: String = "android"
)
data class ParentDeviceRegisterResponse(
    val status: String,
    val message: String,

    @SerializedName("device_id")
    val deviceId: String,

    val platform: String,

    @SerializedName("is_active")
    val isActive: Boolean
)

data class ForgotPasswordRequest(
    val email: String
)

data class ForgotPasswordResponse(
    val status: String,
    val message: String
)


data class ChangePasswordRequest(
    @SerializedName("current_password")
    val currentPassword: String,

    @SerializedName("new_password")
    val newPassword: String
)

data class ChangePasswordResponse(
    val status: String,
    val message: String
)


data class ParentPreferencesResponse(
    val notify_potential_concerns: Boolean,
    val notify_review_reminders: Boolean,
    val notify_privacy_changes: Boolean,
    val notify_product_updates: Boolean,
    val quiet_hours_enabled: Boolean,
    val quiet_hours_start: String,
    val quiet_hours_end: String,
    val privacy_safety_alerts: Boolean,
    val privacy_multilingual_analysis: Boolean,
    val privacy_review_reminders: Boolean,
    val privacy_activity_summaries: Boolean,
    val alert_display_compact: Boolean,
    val alert_display_show_risk: Boolean,
    val alert_display_show_language: Boolean,
    val alert_display_show_source: Boolean,
    val alert_display_show_why: Boolean
)

data class ParentPreferencesUpdate(
    val notify_potential_concerns: Boolean? = null,
    val notify_review_reminders: Boolean? = null,
    val notify_privacy_changes: Boolean? = null,
    val notify_product_updates: Boolean? = null,
    val quiet_hours_enabled: Boolean? = null,
    val quiet_hours_start: String? = null,
    val quiet_hours_end: String? = null,
    val privacy_safety_alerts: Boolean? = null,
    val privacy_multilingual_analysis: Boolean? = null,
    val privacy_review_reminders: Boolean? = null,
    val privacy_activity_summaries: Boolean? = null,
    val alert_display_compact: Boolean? = null,
    val alert_display_show_risk: Boolean? = null,
    val alert_display_show_language: Boolean? = null,
    val alert_display_show_source: Boolean? = null,
    val alert_display_show_why: Boolean? = null
)

