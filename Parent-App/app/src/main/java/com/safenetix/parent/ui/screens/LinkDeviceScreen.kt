package com.safenetix.parent.ui.screens

import android.content.Intent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.ui.theme.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.*
import kotlinx.coroutines.delay

@Composable
private fun PairingCountdown(expiresAt: String?) {
    var remainingSeconds by remember(expiresAt) {
        mutableLongStateOf(0L)
    }

    LaunchedEffect(expiresAt) {
        while (true) {
            val expiryMillis = runCatching {
                java.time.LocalDateTime.parse(expiresAt)
                    .toInstant(java.time.ZoneOffset.UTC)
                    .toEpochMilli()
            }.getOrNull()

            remainingSeconds = if (expiryMillis != null) {
                ((expiryMillis - System.currentTimeMillis()) / 1000)
                    .coerceAtLeast(0)
            } else {
                0L
            }

            if (remainingSeconds <= 0) break
            kotlinx.coroutines.delay(1000)
        }
    }

    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60

    Text(
        text = if (remainingSeconds > 0) {
            "Expires in %02d:%02d".format(minutes, seconds)
        } else {
            "Code expired"
        },
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (remainingSeconds > 60) {
            Color(0xFF1A7A4A)
        } else {
            Color(0xFFB42318)
        }
    )
}

@Composable
fun LinkDeviceScreen(
    child: Child,
    pairingCode: String,
    expiresAt: String?,
    isGenerating: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onGenerateCode: () -> Unit
) {
    val context = LocalContext.current
    val spacedCode = pairingCode.chunked(4).joinToString(" ")
    Text(
        "CHILD ID: ${child.id}",
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = Blue
    )
    Spacer(Modifier.height(12.dp))

    SubScreen(
        title = "Link ${child.nickname}'s phone",
        subtitle = "Connect your child's phone so SafeNetix can check supported chats.",
        onBack = onBack,
        bottomBar = { SaveBar("Done", onDone) }
    ) {
        // Pairing code card
        Text(
            text = "CHILD ID: ${child.id}",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Blue
        )

        Spacer(Modifier.height(12.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .softCard(20.dp)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "PAIRING CODE",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = Slate
            )
            Spacer(Modifier.height(10.dp))
            if (isGenerating) {
                Text(
                    "Generating...",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = Slate
                )
            } else {
                Text(
                    spacedCode.ifBlank { "--------" },
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp,
                    color = Navy
                )
            }
            Spacer(Modifier.height(14.dp))

            Spacer(Modifier.height(14.dp))

            if (pairingCode.isNotBlank() && !isGenerating) {
                PairingCountdown(expiresAt = expiresAt)
            }

            Spacer(Modifier.height(8.dp))

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    fontSize = 13.sp,
                    color = Color(0xFFB42318),
                    textAlign = TextAlign.Center
                )
            }

            if (child.deviceLinked) {
                Pill("Device linked", Color(0xFFE6F5EE), Color(0xFF1A7A4A), fontSize = 12.sp, hPad = 12.dp, vPad = 5.dp)
            } else {
                Pill("Waiting for your child's phone", AmberLight, Color(0xFF9A6000), fontSize = 12.sp, hPad = 12.dp, vPad = 5.dp)
            }
        }

        Spacer(Modifier.height(24.dp))

        SectionTitle("How to link")
        Column(
            Modifier
                .fillMaxWidth()
                .softCard(16.dp)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            listOf(
                "Install SafeNetix on your child's Android phone.",
                "Choose “Child device” when it opens.",
                "Enter the pairing code shown above.",
                "Allow the Android permissions when your child's phone asks."
            ).forEachIndexed { i, step ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier.padding(top = 1.dp).size(24.dp).background(IceBlue, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${i + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Navy)
                    }
                    Text(step, fontSize = 14.sp, lineHeight = 22.sp, color = Navy, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        InfoBanner("Android permissions such as Accessibility and notification access are granted on your child's phone, not this one.")

        Spacer(Modifier.height(20.dp))
        OutlineAction(
            if (isGenerating) "Generating code..." else "Generate new code",
            onGenerateCode
        )
        OutlineAction("Share code", {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "Your SafeNetix pairing code: $pairingCode")
            }
            runCatching { context.startActivity(Intent.createChooser(send, null)) }
        })

    }
}