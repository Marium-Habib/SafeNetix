package com.safenetix.parent.data.network

import com.google.gson.annotations.SerializedName

data class ParentConsentRequest(
    @SerializedName("consent_accepted")
    val consentAccepted: Boolean
)