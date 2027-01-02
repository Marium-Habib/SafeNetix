package com.safenetix.parent.data.network

import com.google.gson.annotations.SerializedName

data class PairingCodeResponse(
    @SerializedName("child_id")
    val childId: Int,

    @SerializedName("pairing_code")
    val pairingCode: String,

    @SerializedName("expires_at")
    val expiresAt: String
)