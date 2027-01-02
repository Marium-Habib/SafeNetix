
package com.safenetix.child

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.safenetix.child.ui.theme.SafeNetixChildTheme
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SafeNetixChildTheme {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()

                val storage = remember {
                    SecureStorage(context)
                }

                var currentScreen by remember {
                    mutableStateOf("start")
                }

                var isLoading by remember {
                    mutableStateOf(false)
                }

                var message by remember {
                    mutableStateOf("")
                }

                var isSuccess by remember {
                    mutableStateOf(false)
                }

                var isVerifyingChild by remember {
                    mutableStateOf(false)
                }

                var verificationMessage by remember {
                    mutableStateOf("")
                }

                var verifiedChildDetails by remember {
                    mutableStateOf<ChildDetailsResponse?>(null)
                }

                var isSendingCommunication by remember {
                    mutableStateOf(false)
                }

                var communicationMessage by remember {
                    mutableStateOf("")
                }

                var communicationSuccess by remember {
                    mutableStateOf(false)
                }

                var deviceId by remember {
                    mutableStateOf(UUID.randomUUID().toString())
                }

                BackHandler(enabled = currentScreen != "start") {
                    currentScreen = "start"
                    message = ""
                    isSuccess = false
                }

                when (currentScreen) {

                    "start" -> {
                        ChildStartScreen(
                            onPairDevice = {
                                deviceId = UUID.randomUUID().toString()
                                message = ""
                                isSuccess = false
                                currentScreen = "pairing"
                            },
                            onCommunicationTest = {
                                message = ""
                                currentScreen = "child_id"
                            }
                        )
                    }

                    "pairing" -> {
                        PairingScreen(
                            isLoading = isLoading,
                            message = message,
                            isSuccess = isSuccess,
                            onPair = { childId, pairingCode ->

                                if (!isLoading) {
                                    scope.launch {
                                        isLoading = true
                                        message = ""
                                        isSuccess = false

                                        try {
                                            val result = withContext(Dispatchers.IO) {
                                                val request = DevicePairRequest(
                                                    child_id = childId,
                                                    pairing_code = pairingCode,
                                                    device_id = deviceId
                                                )

                                                ApiClient.pairingApi
                                                    .pairDevice(request)
                                            }

                                            if (result.isSuccessful) {
                                                val response = result.body()

                                                if (
                                                    response != null &&
                                                    response.status == "success" &&
                                                    response.device_id.isNotBlank() &&
                                                    response.device_token.isNotBlank()
                                                ) {
                                                    storage.saveCredentials(
                                                        response.device_id,
                                                        response.device_token
                                                    )

                                                    storage.saveChildId(response.child_id)

                                                    isSuccess = true
                                                    message = "Device linked successfully!"

                                                    currentScreen = "start"

                                                    Toast.makeText(
                                                        context,
                                                        "Device linked successfully!",
                                                        Toast.LENGTH_SHORT
                                                    ).show()

                                                } else {
                                                    message = "Invalid response from server."
                                                }

                                            } else {
                                                val errorMessage =
                                                    result.errorBody()?.string()?.let {
                                                        try {
                                                            Gson().fromJson(
                                                                it,
                                                                ApiErrorResponse::class.java
                                                            )?.detail
                                                        } catch (e: Exception) {
                                                            null
                                                        }
                                                    }

                                                message = errorMessage
                                                    ?: "Pairing failed. Please try again."
                                            }

                                        } catch (e: Exception) {
                                            message =
                                                "Unable to connect. Check your internet and try again."
                                        } finally {
                                            isLoading = false
                                        }
                                    }
                                }
                            }
                        )
                    }


                    "child_id" -> {
                        ChildIdEntryScreen(
                            isLoading = isVerifyingChild,
                            message = verificationMessage,
                            onVerifyChild = { childId ->

                                if (!isVerifyingChild) {
                                    scope.launch {
                                        isVerifyingChild = true
                                        verificationMessage = ""
                                        verifiedChildDetails = null

                                        try {
                                            val savedDeviceId = storage.getDeviceId()
                                            val savedDeviceToken = storage.getDeviceToken()

                                            if (
                                                savedDeviceId.isNullOrBlank() ||
                                                savedDeviceToken.isNullOrBlank()
                                            ) {
                                                verificationMessage =
                                                    "This device is not paired. Please pair first."
                                            } else {
                                                val result = withContext(Dispatchers.IO) {
                                                    ApiClient.childDetailsApi.getPairedChildDetails(
                                                        authorization = "Bearer $savedDeviceToken",
                                                        deviceId = savedDeviceId,
                                                        childId = childId
                                                    )
                                                }

                                                if (result.isSuccessful) {
                                                    val details = result.body()

                                                    if (details != null) {
                                                        verifiedChildDetails = details
                                                        currentScreen = "verified_child"

                                                        Toast.makeText(
                                                            context,
                                                            "Child verified: ${details.child_name}",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    } else {
                                                        verificationMessage =
                                                            "Invalid response from server."
                                                    }
                                                } else {
                                                    verificationMessage =
                                                        when (result.code()) {
                                                            401 -> "Device authentication failed. Please pair again."
                                                            403 -> "This Child ID is not paired with this device."
                                                            404 -> "Child not found."
                                                            else -> "Verification failed. Please try again."
                                                        }
                                                }
                                            }
                                        } catch (e: Exception) {
                                            verificationMessage =
                                                "Unable to connect. Check your internet and try again."
                                        } finally {
                                            isVerifyingChild = false
                                        }
                                    }
                                }
                            }
                        )
                    }

                    "verified_child" -> {
                        val childDetails = verifiedChildDetails

                        if (childDetails != null) {
                            VerifiedChildScreen(
                                child = childDetails,
                                onContinue = {
                                    currentScreen = "communication_test"
                                }
                            )
                        } else {
                            currentScreen = "child_id"
                        }
                    }

                    "communication_test" -> {
                        CommunicationTestScreen(
                            isLoading = isSendingCommunication,
                            message = communicationMessage,
                            isSuccess = communicationSuccess,

                            onSendMessage = { sender, messageContent ->

                                if (!isSendingCommunication) {
                                    scope.launch {
                                        isSendingCommunication = true
                                        communicationMessage = ""
                                        communicationSuccess = false

                                        try {
                                            val childDetails = verifiedChildDetails
                                            val savedDeviceId = storage.getDeviceId()
                                            val savedDeviceToken = storage.getDeviceToken()

                                            if (childDetails == null) {
                                                communicationMessage = "Please verify the child first."
                                            } else if (
                                                savedDeviceId.isNullOrBlank() ||
                                                savedDeviceToken.isNullOrBlank()
                                            ) {
                                                communicationMessage = "Device credentials missing. Please pair again."
                                            } else {
                                                val request = CommunicationCreateRequest(
                                                    child_id = childDetails.child_id,
                                                    sender = sender,
                                                    message_content = messageContent,
                                                    platform = childDetails.platform,
                                                    conversation_id = "evaluation-${UUID.randomUUID()}"
                                                )

                                                val result = withContext(Dispatchers.IO) {
                                                    ApiClient.communicationApi.sendCommunication(
                                                        authorization = "Bearer $savedDeviceToken",
                                                        deviceId = savedDeviceId,
                                                        request = request
                                                    )
                                                }

                                                if (result.isSuccessful) {
                                                    val response = result.body()

                                                    if (response != null) {
                                                        communicationSuccess = true
                                                        communicationMessage =
                                                            "Message submitted. Record ID: ${response.record_id}. AI Analysis Status: ${response.analysis_status}"
                                                    } else {
                                                        communicationMessage = "Invalid response from server."
                                                    }
                                                } else {
                                                    val errorMessage = result.errorBody()?.string()?.let {
                                                        try {
                                                            Gson().fromJson(
                                                                it,
                                                                ApiErrorResponse::class.java
                                                            )?.detail
                                                        } catch (e: Exception) {
                                                            null
                                                        }
                                                    }

                                                    communicationMessage =
                                                        errorMessage ?: "Message submission failed. HTTP ${result.code()}"
                                                }
                                            }
                                        } catch (e: Exception) {
                                            communicationMessage =
                                                "Unable to connect. Check your internet and try again."
                                        } finally {
                                            isSendingCommunication = false
                                        }
                                    }
                                }
                            }

                        )
                    }

                }
            }
        }
    }
}
