package com.safenetix.parent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.safenetix.parent.ui.screens.*
import com.safenetix.parent.ui.theme.SafeNetixTheme
import kotlinx.coroutines.delay
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.safenetix.parent.data.network.ApiClient
import com.safenetix.parent.data.network.ParentRegisterRequest
import kotlinx.coroutines.launch
import android.widget.Toast
import com.safenetix.parent.data.network.ChildCreateRequest
import com.safenetix.parent.data.network.ParentLoginRequest
import com.safenetix.parent.data.network.ChildConsentRequest
import com.safenetix.parent.data.network.ChildMonitoringRequest
import com.safenetix.parent.data.network.ParentDeviceRegisterRequest
import com.safenetix.parent.data.network.ForgotPasswordRequest
import com.safenetix.parent.data.network.ParentProfileUpdateRequest
import com.safenetix.parent.data.network.ChangePasswordRequest
import com.safenetix.parent.data.network.ParentConsentRequest
import com.safenetix.parent.data.network.ParentConsentResponse

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SafeNetixTheme {
                val coroutineScope = rememberCoroutineScope()
                var fcmToken by remember { mutableStateOf("") }
                val deviceId = remember {
                    val prefs = getSharedPreferences("safenetix_device", MODE_PRIVATE)

                    prefs.getString("device_id", null) ?: java.util.UUID.randomUUID().toString().also {
                        prefs.edit().putString("device_id", it).apply()
                    }
                }
                android.util.Log.d("SafeNetixDevice", "Parent Device ID: $deviceId")
                LaunchedEffect(Unit) {
                    FirebaseMessaging.getInstance().token
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                fcmToken = task.result
                                android.util.Log.d(
                                    "SafeNetixFCM",
                                    "FCM token retrieved successfully"
                                )
                            } else {
                                android.util.Log.e(
                                    "SafeNetixFCM",
                                    "FCM token retrieval failed",
                                    task.exception
                                )
                            }
                        }
                }
                val notificationPermissionLauncher =
                    rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) { isGranted ->
                        if (isGranted) {
                            // Notification permission granted
                        } else {
                            // Notification permission denied
                        }
                    }

                var notificationPermissionRequested by rememberSaveable {
                    mutableStateOf(false)
                }
                var screen by rememberSaveable { mutableStateOf("splash") }
                var splashExiting by remember { mutableStateOf(false) }
                var isGuardian by rememberSaveable { mutableStateOf(false) }
                var hasReviewed by rememberSaveable { mutableStateOf(false) }
                var parentName by rememberSaveable { mutableStateOf("Parent Account") }
                var parentEmail by rememberSaveable { mutableStateOf("parent@example.com") }
                var pendingParentPassword by remember { mutableStateOf("") }
                var parentAccessToken by remember { mutableStateOf("") }
                var parentPreferences by remember {
                    mutableStateOf<com.safenetix.parent.data.network.ParentPreferencesResponse?>(null)
                }
                var parentConsentAccepted by remember {
                    mutableStateOf<Boolean?>(null)
                }

                var isCheckingParentConsent by remember {
                    mutableStateOf(false)
                }
                var isSubmittingParentConsent by remember {
                    mutableStateOf(false)
                }

                var parentConsentError by remember {
                    mutableStateOf<String?>(null)
                }
                var isRegistering by remember { mutableStateOf(false) }
                var profileBack by rememberSaveable { mutableStateOf("consent") }
                var profileDone by rememberSaveable { mutableStateOf("dashboard") }
                var editingChildId by rememberSaveable { mutableStateOf<Int?>(null) }
                var linkChildId by rememberSaveable { mutableStateOf<Int?>(null) }
                var linkDone by rememberSaveable { mutableStateOf("dashboard") }
                var childrenBack by rememberSaveable { mutableStateOf("dashboard") }
                var privacyBack by rememberSaveable { mutableStateOf("settings") }
                var privacyInfoBack by rememberSaveable { mutableStateOf("consent") }
                var passwordBack by rememberSaveable { mutableStateOf("settings") }
                var selectedAlertId by rememberSaveable { mutableStateOf(1) }

                LaunchedEffect(Unit) {
                    if (screen == "splash") {
                        delay(1700)
                        splashExiting = true
                        delay(300)
                        screen = "welcome"
                    }
                }
                LaunchedEffect(screen) {
                    if (
                        screen == "welcome" &&
                        !notificationPermissionRequested
                    ) {
                        notificationPermissionRequested = true

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

                            val permissionStatus = ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.POST_NOTIFICATIONS
                            )

                            if (permissionStatus != PackageManager.PERMISSION_GRANTED) {
                                notificationPermissionLauncher.launch(
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
                            }
                        }
                    }
                }

                // childId = null means "add a new child"
                fun openChildForm(childId: Int?, back: String, done: String) {
                    editingChildId = childId
                    profileBack = back
                    profileDone = done
                    screen = "profile"
                }

                fun openLink(childId: Int, done: String) {
                    linkChildId = childId
                    linkDone = done
                    screen = "link-device"
                }

                fun openChildren(back: String) {
                    childrenBack = back
                    screen = "children"
                }

                fun openPrivacy(back: String) {
                    privacyBack = back
                    screen = "privacy"
                }

                fun openAlert(id: Int) {
                    selectedAlertId = id
                    screen = "alert-detail"
                }

                fun handleNav(tab: NavTab) {
                    when (tab) {
                        NavTab.Home -> screen = "dashboard"
                        NavTab.Alerts -> screen = "alerts"
                        NavTab.Child -> openChildren("dashboard")
                        NavTab.Settings -> screen = "settings"
                    }
                }

                // Every row on the Settings screen comes through here
                fun openFromSettings(route: String) {
                    when (route) {
                        "profile" -> openChildren("settings")
                        "privacy" -> openPrivacy("settings")
                        "change-password" -> {
                            passwordBack = "settings"
                            screen = "change-password"
                        }
                        "account", "alert-display", "notification-preferences",
                        "monitoring-permissions", "consent-settings", "data-access", "help", "about" -> screen = route
                        else -> { }
                    }
                }

                // Where the phone's back button goes from each screen
                val backTarget: String? = when (screen) {
                    "login" -> "welcome"
                    "forgot" -> "login"
                    "register" -> "login"
                    "consent" -> "register"
                    "privacy-info" -> privacyInfoBack
                    "profile" -> profileBack
                    "link-device" -> linkDone
                    "children" -> childrenBack
                    "alerts" -> "dashboard"
                    "alert-detail" -> "alerts"
                    "settings" -> "dashboard"
                    "account", "alert-display", "notification-preferences",
                    "monitoring-permissions", "consent-settings", "data-access", "help", "about" -> "settings"
                    "change-password" -> passwordBack
                    "privacy" -> privacyBack
                    else -> null
                }
                BackHandler(enabled = backTarget != null) { backTarget?.let { screen = it } }

                when (screen) {
                    "splash" -> SplashScreen(exiting = splashExiting)
                    "welcome" -> WelcomeScreen(onGetStarted = { screen = "login" })
                    "login" -> LoginScreen(
                        onBack = { screen = "welcome" },
                        onRegister = { screen = "register" },
                        onSignIn = { email, password ->
                            coroutineScope.launch {
                                parentAccessToken = ""
                                parentPreferences = null
                                try {
                                    val response = ApiClient.parentApi.loginParent(
                                        ParentLoginRequest(
                                            email = email,
                                            password = password
                                        )
                                    )

                                    parentAccessToken = response.accessToken
                                    FirebaseMessaging.getInstance().token
                                        .addOnSuccessListener { token ->
                                            coroutineScope.launch {
                                                try {
                                                    val deviceResponse = ApiClient.parentApi.registerParentDevice(
                                                        authorization = "Bearer ${response.accessToken}",
                                                        request = ParentDeviceRegisterRequest(
                                                            deviceId = deviceId,
                                                            fcmToken = token
                                                        )
                                                    )

                                                    android.util.Log.d(
                                                        "SafeNetixFCM",
                                                        deviceResponse.message
                                                    )

                                                } catch (e: Exception) {
                                                    android.util.Log.e(
                                                        "SafeNetixFCM",
                                                        "Parent device registration failed",
                                                        e
                                                    )
                                                }
                                            }
                                        }
                                    parentName = response.parent.fullName
                                    parentEmail = response.parent.email

                                    isCheckingParentConsent = true

                                    try {
                                        val consentResponse = ApiClient.parentApi.getParentConsent(
                                            authorization = "Bearer ${response.accessToken}"
                                        )

                                        parentConsentAccepted = consentResponse.consentAccepted

                                        screen = if (consentResponse.consentAccepted) {
                                            "dashboard"
                                        } else {
                                            "parent-consent"
                                        }

                                    } catch (e: Exception) {
                                        android.util.Log.e(
                                            "SafeNetixConsent",
                                            "Failed to verify parent consent",
                                            e
                                        )

                                        parentAccessToken = ""
                                        parentPreferences = null
                                        screen = "login"
                                        return@launch

                                        Toast.makeText(
                                            this@MainActivity,
                                            "Unable to verify consent. Please sign in again.",
                                            Toast.LENGTH_LONG
                                        ).show()

                                    } finally {
                                        isCheckingParentConsent = false
                                    }
                                    try {
                                        parentPreferences = ApiClient.parentApi.getParentPreferences(
                                            authorization = "Bearer ${response.accessToken}"
                                        )
                                    } catch (e: Exception) {
                                        parentPreferences = null
                                        android.util.Log.e(
                                            "SafeNetixPreferences",
                                            "Failed to load parent preferences",
                                            e
                                        )
                                    }

                                } catch (e: Exception) {
                                    android.util.Log.e("SafeNetixLogin", "Login failed", e)

                                    Toast.makeText(
                                        this@MainActivity,
                                        "Login failed. Please check your email and password.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        onForgotPassword = { screen = "forgot" }
                    )
                    "forgot" -> ForgotPasswordScreen(
                        onBack = { screen = "login" },
                        onBackToSignIn = { screen = "login" },
                        onSendResetLink = { email, onResult ->
                            coroutineScope.launch {
                                try {
                                    ApiClient.parentApi.forgotPassword(
                                        ForgotPasswordRequest(email = email)
                                    )
                                    onResult(true)

                                } catch (e: Exception) {
                                    android.util.Log.e(
                                        "SafeNetixForgotPassword",
                                        "Password reset request failed",
                                        e
                                    )
                                    onResult(false)
                                }
                            }
                        }
                    )
                    "register" -> RegisterScreen(
                        onBack = { screen = "login" },
                        onSignIn = { screen = "login" },
                        onConsent = { name, email, password ->
                            parentName = name
                            parentEmail = email
                            pendingParentPassword = password
                            screen = "consent"
                        }
                    )
                    "consent" -> ConsentScreen(
                        onBack = { screen = "register" },
                        onContinue = {
                            if (!isRegistering) {
                                coroutineScope.launch {
                                    isRegistering = true

                                    try {
                                        val response = ApiClient.parentApi.registerParent(
                                            ParentRegisterRequest(
                                                email = parentEmail,
                                                password = pendingParentPassword,
                                                fullName = parentName,
                                                consentAccepted = true
                                            )
                                        )

                                        parentAccessToken = response.accessToken
                                        parentName = response.parent.fullName
                                        parentEmail = response.parent.email
                                        pendingParentPassword = ""

                                        openChildForm(null, "consent", "dashboard")

                                    } catch (e: Exception) {
                                        android.util.Log.e("SafeNetixRegister", "Registration failed", e)
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Registration failed. Please check your connection and try again.",
                                            Toast.LENGTH_LONG
                                        ).show()

                                    } finally {
                                        isRegistering = false
                                    }
                                }
                            }
                        },
                        onReadPrivacy = {
                            privacyInfoBack = "consent"
                            screen = "privacy-info"
                        },
                        isGuardian = isGuardian,
                        hasReviewed = hasReviewed,
                        onGuardianChange = { isGuardian = !isGuardian },
                        onReviewedChange = { hasReviewed = !hasReviewed }
                    )
                    "privacy-info" -> PrivacyInformationScreen(onBack = { screen = privacyInfoBack })
                    "parent-consent" -> ParentConsentScreen(
                        onBack = {
                            parentAccessToken = ""
                            parentConsentError = null
                            screen = "login"
                        },
                        onAccept = {
                            if (!isSubmittingParentConsent) {
                                coroutineScope.launch {
                                    isSubmittingParentConsent = true
                                    parentConsentError = null

                                    try {
                                        val response = ApiClient.parentApi.updateParentConsent(
                                            authorization = "Bearer $parentAccessToken",
                                            request = ParentConsentRequest(
                                                consentAccepted = true
                                            )
                                        )

                                        parentConsentAccepted = response.consentAccepted

                                        if (response.consentAccepted) {
                                            screen = "dashboard"
                                        } else {
                                            parentConsentError =
                                                "Consent could not be confirmed. Please try again."
                                        }

                                    } catch (e: Exception) {
                                        android.util.Log.e(
                                            "SafeNetixConsent",
                                            "Failed to save parent consent",
                                            e
                                        )

                                        parentConsentError =
                                            "Unable to save consent. Please check your connection and try again."

                                    } finally {
                                        isSubmittingParentConsent = false
                                    }
                                }
                            }
                        },
                        isSubmitting = isSubmittingParentConsent,
                        errorMessage = parentConsentError
                    )

                    "profile" -> {
                        val editing = vm.children.firstOrNull { it.id == editingChildId }
                        ChildProfileScreen(
                            initial = editing,
                            isOnboarding = profileBack == "consent",
                            onBack = { screen = profileBack },
                            onSkip = { screen = profileDone },
                            onSave = { nickname, age, language, platform, palette ->
                                if (editing == null) {
                                    coroutineScope.launch {
                                        try {
                                            val response = ApiClient.parentApi.createChild(
                                                authorization = "Bearer $parentAccessToken",
                                                request = ChildCreateRequest(
                                                    childName = nickname,
                                                    ageRange = age,
                                                    platform = platform
                                                )
                                            )

                                            val child = vm.addBackendChild(
                                                response = response,
                                                language = language,
                                                paletteIndex = palette
                                            )

                                            openLink(child.id, profileDone)

                                        } catch (e: Exception) {
                                            android.util.Log.e(
                                                "SafeNetixChild",
                                                "Child creation failed",
                                                e
                                            )

                                            Toast.makeText(
                                                this@MainActivity,
                                                "Unable to create child profile. Please try again.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                } else {
                                    vm.updateChild(editing.id, nickname, age, language, platform, palette)
                                    screen = profileDone
                                }
                            },
                            onRemove = {
                                editing?.let { vm.removeChild(it.id) }
                                screen = profileDone
                            }
                        )
                    }
                    "link-device" -> {
                        val child = vm.children.firstOrNull { it.id == linkChildId }

                        if (child != null) {

                            LaunchedEffect(child.id, parentAccessToken) {
                                vm.generatePairingCode(parentAccessToken, child.id)
                            }

                            LinkDeviceScreen(
                                child = child,
                                pairingCode = vm.pairingCode?.pairingCode.orEmpty(),
                                expiresAt = vm.pairingCode?.expiresAt,
                                isGenerating = vm.isGeneratingPairingCode,
                                errorMessage = vm.pairingCodeError,
                                onBack = { screen = linkDone },
                                onDone = { screen = linkDone },
                                onGenerateCode = {
                                    vm.generatePairingCode(parentAccessToken, child.id)
                                }
                            )

                        } else {
                            LaunchedEffect(Unit) {
                                screen = linkDone
                            }
                        }
                    }
                    "children" -> ChildrenScreen(
                        children = vm.children,
                        selectedId = vm.selectedChild?.id,
                        onBack = { screen = childrenBack },
                        onNavChange = { handleNav(it) },
                        onSelect = { vm.selectedChildId = it },
                        onEdit = { openChildForm(it, "children", "children") },
                        onLink = { openLink(it, "children") },
                        onAdd = { openChildForm(null, "children", "children") }
                    )


                    "dashboard" -> {
                        LaunchedEffect(parentAccessToken) {
                            if (parentAccessToken.isNotBlank()) {
                                try {
                                    val responses = ApiClient.parentApi.getChildren(
                                        authorization = "Bearer $parentAccessToken"
                                    )

                                    vm.loadBackendChildren(responses)

                                } catch (e: Exception) {
                                    android.util.Log.e(
                                        "SafeNetixChildren",
                                        "Failed to load children",
                                        e
                                    )

                                    Toast.makeText(
                                        this@MainActivity,
                                        "Unable to load child profiles. Please try again.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }

                        val child = vm.selectedChild

                        DashboardScreen(
                            children = vm.children,
                            selectedChild = child,
                            alerts = vm.alertsFor(child?.id),
                            reviewedIds = vm.reviewedIds,
                            onSelectChild = { vm.selectedChildId = it },
                            onNavChange = { handleNav(it) },
                            onOpenAlerts = { screen = "alerts" },
                            onOpenAlert = { openAlert(it) },
                            onAddChild = {
                                openChildForm(null, "dashboard", "dashboard")
                            },
                            onManageChildren = { openChildren("dashboard") },
                            onLinkDevice = {
                                child?.let { openLink(it.id, "dashboard") }
                            },
                            onOpenPrivacy = { openPrivacy("dashboard") }
                        )
                    }

                    "alerts" -> {
                        LaunchedEffect(parentAccessToken) {
                            if (parentAccessToken.isNotBlank()) {
                                vm.fetchBackendAlerts(parentAccessToken)
                            }
                        }

                        val child = vm.selectedChild

                        val childAlerts = vm.backendAlerts
                            .filter { it.childId == child?.id }
                            .map { vm.toAlertItem(it) }

                        AlertsScreen(
                            childName = child?.nickname,
                            alerts = childAlerts,
                            reviewedIds = vm.reviewedIds,
                            savedIds = vm.savedIds,
                            readIds = vm.readIds,
                            onNavChange = { handleNav(it) },
                            onOpenDetail = { openAlert(it) },
                            onMarkAllRead = {
                                childAlerts.forEach { alert ->
                                    vm.updateBackendAlertStatus(
                                        accessToken = parentAccessToken,
                                        alertId = alert.id,
                                        isRead = true
                                    )
                                }
                            }
                        )
                    }
                    "alert-detail" -> {
                        val alert = vm.backendAlerts
                            .firstOrNull { it.id == selectedAlertId }
                            ?.let { vm.toAlertItem(it) }

                        if (alert != null) {

                            LaunchedEffect(alert.id) {
                                vm.updateBackendAlertStatus(
                                    accessToken = parentAccessToken,
                                    alertId = alert.id,
                                    isRead = true
                                )
                            }

                            AlertDetailsScreen(
                                alert = alert,
                                alreadyReviewed = alert.id in vm.reviewedIds,
                                savedForLater = alert.id in vm.savedIds,
                                onBack = { screen = "alerts" },
                                onMarkReviewed = {
                                    vm.markReviewed(alert.id)
                                    vm.updateBackendAlertStatus(
                                        accessToken = parentAccessToken,
                                        alertId = alert.id,
                                        isReviewed = true
                                    )
                                },
                                onKeepForLater = {
                                    vm.keepForLater(alert.id)
                                    screen = "alerts"
                                },
                                onToggleSaved = {
                                    vm.toggleSaved(alert.id)

                                    val isCurrentlySaved = alert.id in vm.savedIds

                                    vm.updateBackendAlertStatus(
                                        accessToken = parentAccessToken,
                                        alertId = alert.id,
                                        isSaved = isCurrentlySaved
                                    )
                                }
                            )
                        } else {
                            LaunchedEffect(Unit) {
                                screen = "alerts"
                            }
                        }
                    }

                    "settings" -> SettingsScreen(
                        parentName = parentName,
                        parentEmail = parentEmail,
                        onNavChange = { handleNav(it) },
                        onOpen = { openFromSettings(it) },
                        onSignOut = {
                            parentAccessToken = ""
                            parentPreferences = null
                            pendingParentPassword = ""
                            screen = "login"
                        },
                        childCount = vm.children.size
                    )

                    "account" -> ParentAccountScreen(
                        name = parentName,
                        email = parentEmail,
                        onBack = { screen = "settings" },
                        onSave = { name, email ->
                            coroutineScope.launch {
                                try {
                                    val response = ApiClient.parentApi.updateCurrentParent(
                                        authorization = "Bearer $parentAccessToken",
                                        request = ParentProfileUpdateRequest(
                                            fullName = name,
                                            email = email
                                        )
                                    )

                                    parentName = response.fullName
                                    parentEmail = response.email

                                    android.util.Log.d(
                                        "SafeNetixAccount",
                                        "Parent account updated successfully"
                                    )

                                    Toast.makeText(
                                        this@MainActivity,
                                        "Account updated successfully",
                                        Toast.LENGTH_SHORT
                                    ).show()

                                    screen = "settings"

                                } catch (e: Exception) {
                                    android.util.Log.e(
                                        "SafeNetixAccount",
                                        "Parent account update failed",
                                        e
                                    )

                                    Toast.makeText(
                                        this@MainActivity,
                                        "Unable to update account. Please try again.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        onChangePassword = {
                            passwordBack = "account"
                            screen = "change-password"
                        }
                    )
                    "change-password" -> ChangePasswordScreen(
                        onBack = { screen = passwordBack },
                        onDone = { currentPassword, newPassword ->

                            coroutineScope.launch {
                                try {
                                    val response = ApiClient.parentApi.changeParentPassword(
                                        authorization = "Bearer $parentAccessToken",
                                        request = ChangePasswordRequest(
                                            currentPassword = currentPassword,
                                            newPassword = newPassword
                                        )
                                    )

                                    Toast.makeText(
                                        this@MainActivity,
                                        response.message,
                                        Toast.LENGTH_LONG
                                    ).show()

                                    screen = passwordBack

                                } catch (e: Exception) {

                                    android.util.Log.e(
                                        "SafeNetixPassword",
                                        "Password update failed",
                                        e
                                    )

                                    Toast.makeText(
                                        this@MainActivity,
                                        "Unable to update password. Check your current password and try again.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    )
                    "alert-display" -> AlertDisplayScreen(onBack = { screen = "settings" })
                    "notification-preferences" -> NotificationPreferencesScreen(
                        onBack = { screen = "settings" },
                        onSave = {},
                        preferences = parentPreferences,

                        onLoad = {
                            coroutineScope.launch {
                                try {
                                    parentPreferences =
                                        ApiClient.parentApi.getParentPreferences(
                                            authorization = "Bearer $parentAccessToken"
                                        )
                                } catch (e: Exception) {
                                    android.util.Log.e(
                                        "SafeNetixPreferences",
                                        "Failed to load preferences",
                                        e
                                    )
                                }
                            }
                        },

                        onSavePreferences = { request ->
                            coroutineScope.launch {
                                android.util.Log.d(
                                    "SafeNetixPreferences",
                                    "Save button callback triggered"
                                )
                                try {
                                    parentPreferences =
                                        ApiClient.parentApi.updateParentPreferences(
                                            authorization = "Bearer $parentAccessToken",
                                            request = request
                                        )
                                    android.util.Log.d(
                                        "SafeNetixPreferences",
                                        "Preferences PATCH successful"
                                    )

                                    screen = "settings"
                                } catch (e: Exception) {
                                    android.util.Log.e(
                                        "SafeNetixPreferences",
                                        "Failed to save preferences",
                                        e
                                    )
                                }
                            }
                        }
                    )
                    "monitoring-permissions" -> MonitoringPermissionsScreen(
                        children = vm.children,
                        child = vm.selectedChild,
                        onSelectChild = { vm.selectedChildId = it },
                        onBack = { screen = "settings" },
                        onSetMonitoring = { id, on ->
                            coroutineScope.launch {
                                try {
                                    val response = ApiClient.parentApi.updateChildMonitoring(
                                        authorization = "Bearer $parentAccessToken",
                                        childId = id,
                                        request = ChildMonitoringRequest(
                                            monitoringActive = on
                                        )
                                    )

                                    vm.applyMonitoringResponse(id, response)

                                } catch (e: Exception) {
                                    android.util.Log.e(
                                        "SafeNetixMonitoring",
                                        "Monitoring update failed",
                                        e
                                    )

                                    Toast.makeText(
                                        this@MainActivity,
                                        "Unable to update monitoring. Please try again.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        onSetMedia = { id, on ->
                            val child = vm.children.firstOrNull { it.id == id }

                            if (child != null) {
                                coroutineScope.launch {
                                    try {
                                        val response = ApiClient.parentApi.updateChildConsent(
                                            authorization = "Bearer $parentAccessToken",
                                            childId = id,
                                            request = ChildConsentRequest(
                                                consentGranted = child.consentGranted,
                                                mediaCaptureAllowed = on
                                            )
                                        )

                                        vm.applyConsentResponse(id, response)

                                    } catch (e: Exception) {
                                        android.util.Log.e(
                                            "SafeNetixMedia",
                                            "Media permission update failed",
                                            e
                                        )

                                        Toast.makeText(
                                            this@MainActivity,
                                            "Unable to update media permission. Please try again.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        },
                        onGrantConsent = { vm.grantConsent(it) },
                        onLinkDevice = { openLink(it, "monitoring-permissions") },
                        onOpenConsent = { screen = "consent-settings" },
                        onAddChild = { openChildForm(null, "settings", "settings") }
                    )
                    "consent-settings" -> ConsentSettingsScreen(
                        children = vm.children,
                        child = vm.selectedChild,
                        onSelectChild = { vm.selectedChildId = it },
                        onBack = { screen = "settings" },
                        onReadPrivacy = {
                            privacyInfoBack = "consent-settings"
                            screen = "privacy-info"
                        },
                        onGrant = { id ->
                            coroutineScope.launch {
                                try {
                                    val response = ApiClient.parentApi.updateChildConsent(
                                        authorization = "Bearer $parentAccessToken",
                                        childId = id,
                                        request = ChildConsentRequest(
                                            consentGranted = true,
                                            mediaCaptureAllowed = false
                                        )
                                    )

                                    vm.applyConsentResponse(id, response)

                                    Toast.makeText(
                                        this@MainActivity,
                                        "Child consent granted successfully.",
                                        Toast.LENGTH_SHORT
                                    ).show()

                                } catch (e: Exception) {
                                    android.util.Log.e(
                                        "SafeNetixConsent",
                                        "Consent grant failed",
                                        e
                                    )

                                    Toast.makeText(
                                        this@MainActivity,
                                        "Unable to grant consent. Please try again.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        onWithdraw = { id ->
                            coroutineScope.launch {
                                try {
                                    val response = ApiClient.parentApi.updateChildConsent(
                                        authorization = "Bearer $parentAccessToken",
                                        childId = id,
                                        request = ChildConsentRequest(
                                            consentGranted = false,
                                            mediaCaptureAllowed = false
                                        )
                                    )

                                    vm.applyConsentResponse(id, response)

                                    Toast.makeText(
                                        this@MainActivity,
                                        "Child consent withdrawn successfully.",
                                        Toast.LENGTH_SHORT
                                    ).show()

                                } catch (e: Exception) {
                                    android.util.Log.e(
                                        "SafeNetixConsent",
                                        "Consent withdrawal failed",
                                        e
                                    )

                                    Toast.makeText(
                                        this@MainActivity,
                                        "Unable to withdraw consent. Please try again.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        onDeleteChildData = { vm.deleteChildData(it) },
                        onDeleteAccount = {
                            vm.clearAll()
                            isGuardian = false
                            hasReviewed = false
                            parentName = "Parent Account"
                            parentEmail = "parent@example.com"
                            screen = "welcome"
                        },
                        onAddChild = { openChildForm(null, "settings", "settings") }
                    )
                    "help" -> HelpScreen(onBack = { screen = "settings" })
                    "about" -> AboutScreen(onBack = { screen = "settings" })
                    "privacy" -> PrivacyControlsScreen(
                        onBack = { screen = privacyBack },
                        preferences = parentPreferences,
                        onLoad = {
                            coroutineScope.launch {
                                try {
                                    parentPreferences =
                                        ApiClient.parentApi.getParentPreferences(
                                            authorization = "Bearer $parentAccessToken"
                                        )
                                } catch (e: Exception) {
                                    android.util.Log.e(
                                        "SafeNetixPrivacy",
                                        "Failed to load privacy preferences",
                                        e
                                    )
                                }
                            }
                        },
                        onSavePreferences = { request ->
                            coroutineScope.launch {
                                try {
                                    parentPreferences =
                                        ApiClient.parentApi.updateParentPreferences(
                                            authorization = "Bearer $parentAccessToken",
                                            request = request
                                        )

                                    Toast.makeText(
                                        this@MainActivity,
                                        "Privacy settings saved successfully.",
                                        Toast.LENGTH_SHORT
                                    ).show()

                                    screen = "settings"

                                } catch (e: Exception) {
                                    android.util.Log.e(
                                        "SafeNetixPrivacy",
                                        "Failed to save privacy preferences",
                                        e
                                    )

                                    Toast.makeText(
                                        this@MainActivity,
                                        "Unable to save privacy settings. Please try again.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}