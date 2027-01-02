package com.safenetix.parent.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*

@Composable
fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    rightSlot: (@Composable () -> Unit)? = null,
    error: String? = null
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = when {
        error != null -> Red
        focused -> Navy
        else -> FieldBorder
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Navy, letterSpacing = 0.1.sp)

        Box(Modifier.fillMaxWidth()) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(fontFamily = Inter, fontSize = 15.sp, color = Navy),
                cursorBrush = SolidColor(Navy),
                visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = if (isPassword) KeyboardType.Password else keyboardType),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .onFocusChanged { focused = it.isFocused },
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(White, RoundedCornerShape(12.dp))
                            .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
                            .padding(start = 16.dp, end = if (rightSlot != null) 48.dp else 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(placeholder, fontSize = 15.sp, color = Grey)
                        }
                        inner()
                    }
                }
            )
            if (rightSlot != null) {
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 14.dp)) { rightSlot() }
            }
        }

        if (error != null) {
            Text(error, fontSize = 12.sp, color = Red, lineHeight = 17.sp)
        }
    }
}

@Composable
fun LoginScreen(
    onBack: () -> Unit,
    onRegister: () -> Unit = {},
    onSignIn: (String, String) -> Unit = { _, _ -> },
    onForgotPassword: () -> Unit = {}
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState())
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

            // Header
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp)) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(6.dp, RoundedCornerShape(16.dp))
                        .background(Navy, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_shield_check), null, Modifier.size(30.dp), tint = Color.Unspecified)
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    "Welcome back",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 34.sp,
                    letterSpacing = (-0.6).sp,
                    color = Navy
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Sign in to manage your child's online-safety settings.",
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    color = Slate
                )
            }

            // Form
            Column(
                Modifier.padding(start = 24.dp, end = 24.dp, top = 32.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                FormField(
                    label = "Email address",
                    value = email,
                    onValueChange = { email = it },
                    placeholder = "Enter your email",
                    keyboardType = KeyboardType.Email
                )

                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    FormField(
                        label = "Password",
                        value = password,
                        onValueChange = { password = it },
                        placeholder = "Enter your password",
                        isPassword = true,
                        passwordVisible = showPassword,
                        rightSlot = {
                            Box(Modifier.clickable { showPassword = !showPassword }) {
                                Icon(
                                    painterResource(if (showPassword) R.drawable.ic_eye else R.drawable.ic_eye_off),
                                    if (showPassword) "Hide password" else "Show password",
                                    tint = Color.Unspecified
                                )
                            }
                        }
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Text(
                            "Forgot password?",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Navy,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier.clickable(onClick = onForgotPassword)
                        )
                    }
                }

                Button(
                    onClick = { onSignIn(email, password) },
                    interactionSource = interaction,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .fillMaxWidth()
                        .height(52.dp)
                        .scale(if (pressed) 0.985f else 1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (pressed) DeepNavy else Navy,
                        contentColor = White
                    )
                ) {
                    Text("Sign In", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("New to SafeNetix?", fontSize = 14.sp, color = Slate)
                    Text(
                        "Create parent account",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Navy,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable(onClick = onRegister)
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Privacy note
            Row(
                Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 36.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    painterResource(R.drawable.ic_shield_small),
                    null,
                    Modifier.padding(top = 1.dp),
                    tint = Color.Unspecified
                )
                Text(
                    "Your account controls access to your child-safety information.",
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                    color = Slate
                )
            }
        }
    }
}