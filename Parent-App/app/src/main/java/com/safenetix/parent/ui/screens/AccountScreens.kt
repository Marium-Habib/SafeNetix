//This has Forgot password, Parent account, and Change password.

package com.safenetix.parent.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*

@Composable
fun ForgotPasswordScreen(
    onBack: () -> Unit,
    onBackToSignIn: () -> Unit,
    onSendResetLink: (String, (Boolean) -> Unit) -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var sent by rememberSaveable { mutableStateOf(false) }
    var isSending by rememberSaveable { mutableStateOf(false) }
    val valid = email.trim().contains("@")

    SubScreen(
        title = "Reset password",
        subtitle = "Enter your account email and we'll send you a link to set a new password.",
        onBack = onBack,
        bottomBar = {
            SaveBar(
                text = when {
                    isSending -> "Sending..."
                    sent -> "Back to sign in"
                    else -> "Send reset link"
                },
                enabled = !isSending && (sent || valid),
                onClick = {
                    if (sent) {
                        onBackToSignIn()
                    } else if (!isSending) {
                        isSending = true
                        onSendResetLink(email.trim()) { success ->
                            isSending = false
                            sent = success
                        }
                    }
                }
            )
        }
    ) {
        if (sent) {
            InfoBanner(
                "If an account exists for this email, password reset instructions will be sent. Check your inbox and spam folder."
            )
        } else {
            FormField(
                label = "Email address",
                value = email,
                onValueChange = { email = it },
                placeholder = "Enter your email",
                keyboardType = KeyboardType.Email
            )

            if (!isSending && email.isNotBlank() && !valid) {
                Text(
                    text = "Please enter a valid email address.",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun ParentAccountScreen(
    name: String,
    email: String,
    onBack: () -> Unit,
    onSave: (String, String) -> Unit,
    onChangePassword: () -> Unit
) {
    var newName by rememberSaveable { mutableStateOf(name) }
    var newEmail by rememberSaveable { mutableStateOf(email) }
    val valid = newName.isNotBlank() && newEmail.trim().contains("@")
    val changed = newName.trim() != name || newEmail.trim() != email

    SubScreen(
        title = "Parent account",
        subtitle = "Update the details SafeNetix uses for your account.",
        onBack = onBack,
        bottomBar = {
            SaveBar("Save changes", { onSave(newName.trim(), newEmail.trim()) }, enabled = valid && changed)
        }
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(Navy),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    newName.trim().take(1).ifEmpty { "P" }.uppercase(),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = White
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        FormCard {
            FormField(label = "Full name", value = newName, onValueChange = { newName = it }, placeholder = "Enter your name")
            FormField(
                label = "Email address",
                value = newEmail,
                onValueChange = { newEmail = it },
                placeholder = "Enter your email",
                keyboardType = KeyboardType.Email
            )
        }
        Spacer(Modifier.height(24.dp))
        SectionTitle("Security")
        GroupCard {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onChangePassword)
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(34.dp).background(IceBlue, RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_set_lock), null, Modifier.size(17.dp), tint = Blue)
                }
                Column(Modifier.weight(1f)) {
                    Text("Change password", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Navy)
                    Text("Update your account password", fontSize = 12.sp, color = Grey)
                }
                Icon(painterResource(R.drawable.ic_chevron_right), null, tint = Color(0xFFC0CCDA))
            }
        }
    }
}

@Composable
private fun EyeToggle(visible: Boolean, onToggle: () -> Unit) {
    Box(Modifier.clickable(onClick = onToggle)) {
        Icon(
            painterResource(if (visible) R.drawable.ic_eye else R.drawable.ic_eye_off),
            if (visible) "Hide password" else "Show password",
            tint = Color.Unspecified
        )
    }
}

@Composable
fun ChangePasswordScreen(
    onBack: () -> Unit,
    onDone: (String, String) -> Unit
){
    var current by rememberSaveable { mutableStateOf("") }
    var newPw by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var showCurrent by rememberSaveable { mutableStateOf(false) }
    var showNew by rememberSaveable { mutableStateOf(false) }
    var showConfirm by rememberSaveable { mutableStateOf(false) }

    val mismatch = confirm.isNotEmpty() && newPw != confirm
    val canSave = current.isNotEmpty() && newPw.length >= 8 && newPw != current && confirm == newPw

    SubScreen(
        title = "Change password",
        subtitle = "Choose a strong password that you don't use anywhere else.",
        onBack = onBack,
        bottomBar = {
            SaveBar(
                "Update password",
                { onDone(current, newPw) },
                enabled = canSave
            )
        } // TODO: call the backend here
    ) {
        FormCard {
            FormField(
                label = "Current password",
                value = current,
                onValueChange = { current = it },
                placeholder = "Enter current password",
                isPassword = true,
                passwordVisible = showCurrent,
                rightSlot = { EyeToggle(showCurrent) { showCurrent = !showCurrent } }
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FormField(
                    label = "New password",
                    value = newPw,
                    onValueChange = { newPw = it },
                    placeholder = "Create a new password",
                    isPassword = true,
                    passwordVisible = showNew,
                    rightSlot = { EyeToggle(showNew) { showNew = !showNew } }
                )
                if (newPw.isNotEmpty() && newPw.length < 8) {
                    Text("Use at least 8 characters.", fontSize = 12.sp, color = Slate)
                } else if (newPw.isNotEmpty() && newPw == current) {
                    Text("Choose a password different from your current one.", fontSize = 12.sp, color = Red)
                }
            }
            FormField(
                label = "Confirm new password",
                value = confirm,
                onValueChange = { confirm = it },
                placeholder = "Re-enter the new password",
                isPassword = true,
                passwordVisible = showConfirm,
                error = if (mismatch) "Passwords do not match" else null,
                rightSlot = { EyeToggle(showConfirm) { showConfirm = !showConfirm } }
            )
        }
    }
}