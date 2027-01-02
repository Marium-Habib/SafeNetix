package com.safenetix.parent.data.network

import com.google.gson.annotations.SerializedName

data class ParentConsentResponse(
    @SerializedName("consent_accepted")
    val consentAccepted: Boolean,

    @SerializedName("consent_at")
    val consentAt: String?
)