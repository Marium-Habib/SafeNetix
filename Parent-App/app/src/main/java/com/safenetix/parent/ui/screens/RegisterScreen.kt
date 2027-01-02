package com.safenetix.parent.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*

@Composable
private fun PasswordToggle(visible: Boolean, onToggle: () -> Unit) {
    Box(Modifier.clickable(onClick = onToggle)) {
        Icon(
            painterResource(if (visible) R.drawable.ic_eye else R.drawable.ic_eye_off),
            if (visible) "Hide password" else "Show password",
            tint = Color.Unspecified
        )
    }
}

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    onSignIn: () -> Unit = {},
    onConsent: (String, String, String) -> Unit = { _, _, _ -> }
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var showConfirm by rememberSaveable { mutableStateOf(false) }
    var agreed by rememberSaveable { mutableStateOf(false) }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val confirmError = if (confirm.isNotEmpty() && password != confirm) "Passwords do not match" else null
    val canSubmit = name.isNotBlank() && email.isNotBlank() && password.length >= 8 &&
            confirmError == null && confirm.isNotEmpty() && agreed

    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Back button
        Row(Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(IceBlue)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_back), "Back", tint = Color.Unspecified)
            }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            // Header
            Spacer(Modifier.height(24.dp))
            Text(
                "Create parent account",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 34.sp,
                letterSpacing = (-0.6).sp,
                color = Navy
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Set up a secure account to manage your child's safety settings.",
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = Slate
            )
            Spacer(Modifier.height(32.dp))

            // Fields
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                FormField(
                    label = "Full name",
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "Enter your name"
                )
                FormField(
                    label = "Email address",
                    value = email,
                    onValueChange = { email = it },
                    placeholder = "Enter your email",
                    keyboardType = KeyboardType.Email
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormField(
                        label = "Password",
                        value = password,
                        onValueChange = { password = it },
                        placeholder = "Create a password",
                        isPassword = true,
                        passwordVisible = showPassword,
                        rightSlot = { PasswordToggle(showPassword) { showPassword = !showPassword } }
                    )
                    if (password.isNotEmpty() && password.length < 8) {
                        Text("Use at least 8 characters.", fontSize = 12.sp, color = Slate)
                    }
                }
                FormField(
                    label = "Confirm password",
                    value = confirm,
                    onValueChange = { confirm = it },
                    placeholder = "Re-enter your password",
                    isPassword = true,
                    passwordVisible = showConfirm,
                    error = confirmError,
                    rightSlot = { PasswordToggle(showConfirm) { showConfirm = !showConfirm } }
                )
            }

            Spacer(Modifier.height(28.dp))

            // Agreement checkbox
            Row(
                Modifier.clickable { agreed = !agreed },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(20.dp)
                        .background(if (agreed) Navy else White, RoundedCornerShape(6.dp))
                        .border(2.dp, if (agreed) Navy else FieldBorder, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (agreed) {
                        Icon(Icons.Filled.Check, null, Modifier.size(13.dp), tint = White)
                    }
                }
                Text(
                    "I understand that SafeNetix provides supportive risk information and does not replace parental judgment.",
                    fontSize = 13.sp,
                    lineHeight = 21.sp,
                    color = Slate
                )
            }

            Spacer(Modifier.height(28.dp))

            // Create Account button
            Button(
                onClick = { onConsent(name.trim(), email.trim(), password) },
                enabled = canSubmit,
                interactionSource = interaction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .scale(if (pressed && canSubmit) 0.985f else 1f),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (pressed) DeepNavy else Navy,
                    contentColor = White,
                    disabledContainerColor = Color(0xFFA8BAC9),
                    disabledContentColor = White
                )
            ) {
                Text("Create Account", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(20.dp))

            // Sign in link
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Already have an account?", fontSize = 14.sp, color = Slate)
                Text(
                    "Sign In",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Navy,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable(onClick = onSignIn)
                )
            }
        }
    }
}