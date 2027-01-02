
package com.safenetix.child

data class DevicePairRequest(
    val child_id: Int,
    val pairing_code: String,
    val device_id: String
)

data class DevicePairResponse(
    val status: String,
    val message: String,
    val child_id: Int,
    val device_id: String,
    val device_token: String,
    val token_type: String = "bearer",
    val expires_at: String? = null
)

data class ApiErrorResponse(
    val detail: String
)


data class CommunicationCreateRequest(
    val child_id: Int,
    val sender: String,
    val message_content: String,
    val platform: String,
    val modality: String = "text",
    val conversation_id: String
)

data class CommunicationCreateResponse(
    val status: String,
    val message: String,
    val record_id: Int,
    val analysis_status: String
)

data class ChildDetailsResponse(
    val child_id: Int,
    val child_name: String,
    val platform: String,
    val monitoring_active: Boolean
)