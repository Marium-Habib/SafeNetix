/* it keeps the children, reviewed alerts, and saved alerts. and adds the consent, monitoring, and delete-data actions:*/
package com.safenetix.parent

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.safenetix.parent.ui.screens.AlertItem
import com.safenetix.parent.ui.screens.Child
import com.safenetix.parent.ui.screens.SampleAlerts
import com.safenetix.parent.data.network.ChildResponse
import com.safenetix.parent.data.network.ChildConsentResponse
import com.safenetix.parent.data.network.ParentAlertResponse
import java.text.SimpleDateFormat
import java.util.Locale
import com.safenetix.parent.data.network.ApiClient
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.safenetix.parent.ui.screens.RiskLevel
import com.safenetix.parent.ui.screens.ChatLine
import com.safenetix.parent.data.network.AlertStatusUpdateRequest
import com.safenetix.parent.data.network.PairingCodeResponse

class AppViewModel : ViewModel() {
    val children = mutableStateListOf<Child>()
    var selectedChildId by mutableStateOf<Int?>(null)
    val reviewedIds = mutableStateListOf<Int>()
    val savedIds = mutableStateListOf<Int>()
    val backendAlerts = mutableStateListOf<ParentAlertResponse>()
    val readIds = mutableStateListOf<Int>()

    var isLoadingAlerts by mutableStateOf(false)

    var alertsError by mutableStateOf<String?>(null)

    var pairingCode by mutableStateOf<PairingCodeResponse?>(null)
        private set

    var isGeneratingPairingCode by mutableStateOf(false)
        private set

    var pairingCodeError by mutableStateOf<String?>(null)
        private set


    /** Children whose alerts and review history were deleted. */
    val clearedChildIds = mutableStateListOf<Int>()

    private var nextChildId = 1

    /** The child currently shown on Dashboard, Alerts, Monitoring and Consent. */
    val selectedChild: Child?
        get() = children.firstOrNull { it.id == selectedChildId } ?: children.firstOrNull()

    /** Demo alerts for one child (empty if the child's data was deleted). */
    fun alertsFor(childId: Int?): List<AlertItem> =
        if (childId == null || childId in clearedChildIds) emptyList()
        else SampleAlerts.filter { it.childId == childId }

    // ───── Children ─────


    fun addChild(
        nickname: String,
        ageRange: String,
        language: String,
        platform: String,
        paletteIndex: Int?,
        consentGranted: Boolean
    ): Child {
        val child = Child(
            id = nextChildId++,
            nickname = nickname,
            ageRange = ageRange,
            language = language,
            platform = platform,
            paletteIndex = paletteIndex,
            consentGranted = consentGranted,
            pairingCode = (100000..999999).random().toString()
        )

        children.add(child)
        selectedChildId = child.id
        return child
    }

    fun addBackendChild(
        response: ChildResponse,
        language: String,
        paletteIndex: Int?
    ): Child {
        val child = Child(
            id = response.id,
            nickname = response.childName,
            ageRange = response.ageRange ?: "",
            language = language,
            platform = response.platform,
            paletteIndex = paletteIndex,
            consentGranted = response.consentGranted,
            monitoringActive = response.monitoringActive,
            mediaCaptureAllowed = response.mediaCaptureAllowed,
            deviceLinked = response.deviceId != null
        )

        children.add(child)
        selectedChildId = child.id
        return child
    }
    fun loadBackendChildren(responses: List<ChildResponse>) {
        val previousSelectedId = selectedChildId

        children.clear()

        responses.forEach { response ->
            children.add(
                Child(
                    id = response.id,
                    nickname = response.childName,
                    ageRange = response.ageRange ?: "",
                    language = "English",
                    platform = response.platform,
                    paletteIndex = null,
                    consentGranted = response.consentGranted,
                    monitoringActive = response.monitoringActive,
                    mediaCaptureAllowed = response.mediaCaptureAllowed,
                    deviceLinked = response.deviceId != null
                )
            )
        }

        selectedChildId = children
            .firstOrNull { it.id == previousSelectedId }?.id
            ?: children.firstOrNull()?.id
    }


    fun updateChild(
        id: Int,
        nickname: String,
        ageRange: String,
        language: String,
        platform: String,
        paletteIndex: Int?
    ) {
        val i = children.indexOfFirst { it.id == id }
        if (i >= 0) {
            children[i] = children[i].copy(
                nickname = nickname,
                ageRange = ageRange,
                language = language,
                platform = platform,
                paletteIndex = paletteIndex
            )
        }
    }

    fun removeChild(id: Int) {
        children.removeAll { it.id == id }
        if (selectedChildId == id) selectedChildId = children.firstOrNull()?.id
    }

    fun markLinked(id: Int) = change(id) {
        it.copy(deviceLinked = true, monitoringActive = it.consentGranted)
    }

    fun generatePairingCode(accessToken: String, childId: Int) {
        if (accessToken.isBlank() || isGeneratingPairingCode) return

        viewModelScope.launch {
            isGeneratingPairingCode = true
            pairingCodeError = null
            pairingCode = null

            try {
                val response = ApiClient.parentApi.generateChildPairingCode(
                    authorization = "Bearer $accessToken",
                    childId = childId
                )

                pairingCode = response

            } catch (e: Exception) {
                android.util.Log.e(
                    "SafeNetixPairing",
                    "Pairing code generation failed",
                    e
                )

                pairingCodeError =
                    "Unable to generate pairing code. Please try again."
            } finally {
                isGeneratingPairingCode = false
            }
        }
    }

    // ───── Consent and monitoring (CONSENT_SETTING) ─────

    fun setMonitoring(id: Int, on: Boolean) = change(id) { it.copy(monitoringActive = on) }

    fun setMedia(id: Int, on: Boolean) = change(id) { it.copy(mediaCaptureAllowed = on) }

    fun grantConsent(id: Int) = change(id) {
        it.copy(consentGranted = true, monitoringActive = it.deviceLinked)
    }

    /** Withdrawing consent switches everything off for that child. */
    fun withdrawConsent(id: Int) = change(id) {
        it.copy(consentGranted = false, monitoringActive = false, mediaCaptureAllowed = false)
    }
    fun applyConsentResponse(
        id: Int,
        response: ChildConsentResponse
    ) = change(id) {
        it.copy(
            consentGranted = response.consentGranted,
            monitoringActive = response.monitoringActive,
            mediaCaptureAllowed = response.mediaCaptureAllowed
        )
    }

    fun applyMonitoringResponse(
        id: Int,
        response: ChildConsentResponse
    ) = change(id) {
        it.copy(
            consentGranted = response.consentGranted,
            monitoringActive = response.monitoringActive,
            mediaCaptureAllowed = response.mediaCaptureAllowed
        )
    }

    private fun change(id: Int, update: (Child) -> Child) {
        val i = children.indexOfFirst { it.id == id }
        if (i >= 0) children[i] = update(children[i])
    }

    // ───── Alerts ─────

    fun markReviewed(id: Int) {
        if (id !in reviewedIds) reviewedIds.add(id)
    }

    fun loadBackendAlerts(alerts: List<ParentAlertResponse>) {
        backendAlerts.clear()
        backendAlerts.addAll(alerts)

        reviewedIds.clear()
        reviewedIds.addAll(
            alerts.filter { it.isReviewed }.map { it.id }
        )

        savedIds.clear()
        savedIds.addAll(
            alerts.filter { it.isSaved }.map { it.id }
        )
        readIds.clear()
        readIds.addAll(
            alerts.filter { it.isRead }.map { it.id }
        )

        alertsError = null
        isLoadingAlerts = false
    }

    fun setAlertsLoading(loading: Boolean) {
        isLoadingAlerts = loading
    }

    fun updateAlertsError(message: String?) {
        alertsError = message
        isLoadingAlerts = false
    }



    fun toAlertItem(alert: ParentAlertResponse): AlertItem {
        val riskLevel = when (alert.riskCategory.trim().uppercase()) {
            "SEVERE" -> RiskLevel.Severe
            "HIGH" -> RiskLevel.High
            "MEDIUM" -> RiskLevel.Medium
            else -> RiskLevel.Low
        }

        return AlertItem(
            id = alert.id,
            childId = alert.childId,
            riskScore = alert.riskScore,
            level = riskLevel,
            title = "${alert.riskCategory} Risk Alert",
            summary = alert.explanation ?: alert.messageContent,
            sourceApp = alert.platform,
            modality = alert.modality,
            language = alert.detectedLanguage ?: "Unknown",
            time = alert.capturedAt ?: alert.createdAt ?: "",
            context = alert.context?.map {
                ChatLine(
                    sender = it.sender,
                    text = it.text
                )
            } ?: emptyList()
        )
    }

    fun fetchBackendAlerts(accessToken: String) {
        if (accessToken.isBlank()) return

        viewModelScope.launch {
            isLoadingAlerts = true
            alertsError = null

            try {
                val authorization = "Bearer $accessToken"

                val alerts = ApiClient.parentApi.getParentAlerts(
                    authorization = authorization
                )

                val detailedAlerts = alerts.map { alert ->
                    ApiClient.parentApi.getAlertDetails(
                        authorization = authorization,
                        alertId = alert.id
                    )
                }

                loadBackendAlerts(detailedAlerts)

            } catch (e: Exception) {
                android.util.Log.e(
                    "SafeNetixAlerts",
                    "Failed to load alerts",
                    e
                )

                updateAlertsError("Unable to load alerts. Please try again.")
            }
        }
    }

    fun keepForLater(id: Int) {
        if (id !in savedIds) savedIds.add(id)
    }

    fun toggleSaved(id: Int) {
        if (id in savedIds) savedIds.remove(id) else savedIds.add(id)
    }

    // ───── Delete data ─────

    fun deleteChildData(childId: Int) {
        val ids = SampleAlerts.filter { it.childId == childId }.map { it.id }
        reviewedIds.removeAll(ids)
        savedIds.removeAll(ids)
        if (childId !in clearedChildIds) clearedChildIds.add(childId)
    }

    fun clearAll() {
        children.clear()
        reviewedIds.clear()
        savedIds.clear()
        clearedChildIds.clear()
        selectedChildId = null
        nextChildId = 1
    }
    fun updateBackendAlertStatus(
        accessToken: String,
        alertId: Int,
        isRead: Boolean? = null,
        isReviewed: Boolean? = null,
        isSaved: Boolean? = null
    ) {
        if (accessToken.isBlank()) return

        viewModelScope.launch {
            try {
                val authorization = "Bearer $accessToken"

                val updatedAlert = ApiClient.parentApi.updateAlertStatus(
                    authorization = authorization,
                    alertId = alertId,
                    request = AlertStatusUpdateRequest(
                        isRead = isRead,
                        isReviewed = isReviewed,
                        isSaved = isSaved
                    )
                )

                val index = backendAlerts.indexOfFirst { it.id == alertId }

                if (index != -1) {
                    backendAlerts[index] = updatedAlert.copy(
                        context = backendAlerts[index].context
                    )

                    if (updatedAlert.isRead) {
                        if (alertId !in readIds) readIds.add(alertId)
                    } else {
                        readIds.remove(alertId)
                    }

                    if (updatedAlert.isReviewed) {
                        if (alertId !in reviewedIds) reviewedIds.add(alertId)
                    } else {
                        reviewedIds.remove(alertId)
                    }

                    if (updatedAlert.isSaved) {
                        if (alertId !in savedIds) savedIds.add(alertId)
                    } else {
                        savedIds.remove(alertId)
                    }
                }

            } catch (e: Exception) {
                android.util.Log.e(
                    "SafeNetixAlerts",
                    "Failed to update alert status",
                    e
                )
            }
        }
    }
}