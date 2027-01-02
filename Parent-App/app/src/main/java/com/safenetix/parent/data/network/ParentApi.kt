
package com.safenetix.parent.data.network

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PATCH
import retrofit2.http.Path
import com.safenetix.parent.data.network.AlertStatusUpdateRequest

interface ParentApi {

    @POST("api/parents/register/")
    suspend fun registerParent(
        @Body request: ParentRegisterRequest
    ): ParentAuthResponse

    @POST("api/parents/login/")
    suspend fun loginParent(
        @Body request: ParentLoginRequest
    ): ParentAuthResponse

    @GET("api/parents/me/")
    suspend fun getCurrentParent(
        @Header("Authorization") authorization: String
    ): ParentResponse

    @GET("api/parents/me/consent/")
    suspend fun getParentConsent(
        @Header("Authorization") authorization: String
    ): ParentConsentResponse

    @PATCH("api/parents/me/consent/")
    suspend fun updateParentConsent(
        @Header("Authorization") authorization: String,
        @Body request: ParentConsentRequest
    ): ParentConsentResponse

    @PATCH("api/parents/me/")
    suspend fun updateCurrentParent(
        @Header("Authorization") authorization: String,
        @Body request: ParentProfileUpdateRequest
    ): ParentResponse

    @PATCH("api/parents/change-password/")
    suspend fun changeParentPassword(
        @Header("Authorization") authorization: String,
        @Body request: ChangePasswordRequest
    ): ChangePasswordResponse

    @POST("api/children/")
    suspend fun createChild(
        @Header("Authorization") authorization: String,
        @Body request: ChildCreateRequest
    ): ChildResponse

    @POST("api/children/{child_id}/pairing-code/")
    suspend fun generateChildPairingCode(
        @Header("Authorization") authorization: String,
        @Path("child_id") childId: Int
    ): PairingCodeResponse

    @GET("api/children/")
    suspend fun getChildren(
        @Header("Authorization") authorization: String
    ): List<ChildResponse>
    @PATCH("api/children/{child_id}/consent/")
    suspend fun updateChildConsent(
        @Header("Authorization") authorization: String,
        @Path("child_id") childId: Int,
        @Body request: ChildConsentRequest
    ): ChildConsentResponse

    @PATCH("api/children/{child_id}/monitoring/")
    suspend fun updateChildMonitoring(
        @Header("Authorization") authorization: String,
        @Path("child_id") childId: Int,
        @Body request: ChildMonitoringRequest
    ): ChildConsentResponse

    @GET("api/alerts/")
    suspend fun getParentAlerts(
        @Header("Authorization") authorization: String
    ): List<ParentAlertResponse>

    @GET("api/alerts/{alert_id}/")
    suspend fun getAlertDetails(
        @Header("Authorization") authorization: String,
        @Path("alert_id") alertId: Int
    ): ParentAlertResponse
    @PATCH("api/alerts/{alert_id}/")
    suspend fun updateAlertStatus(
        @Header("Authorization") authorization: String,
        @Path("alert_id") alertId: Int,
        @Body request: AlertStatusUpdateRequest
    ): ParentAlertResponse
    @POST("api/parent-devices/register/")
    suspend fun registerParentDevice(
        @Header("Authorization") authorization: String,
        @Body request: ParentDeviceRegisterRequest
    ): ParentDeviceRegisterResponse

    @POST("api/parents/forgot-password/")
    suspend fun forgotPassword(
        @Body request: ForgotPasswordRequest
    ): ForgotPasswordResponse

    @GET("api/preferences/")
    suspend fun getParentPreferences(
        @Header("Authorization") authorization: String
    ): ParentPreferencesResponse

    @PATCH("api/preferences/")
    suspend fun updateParentPreferences(
        @Header("Authorization") authorization: String,
        @Body request: ParentPreferencesUpdate
    ): ParentPreferencesResponse

}
