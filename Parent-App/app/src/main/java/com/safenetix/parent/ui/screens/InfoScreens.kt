//screens handled  Help and support, and About SafeNetix.

package com.safenetix.parent.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*

// TODO: change this to your real support email address
private const val SupportEmail = "support@example.com"

@Composable
private fun InfoRow(icon: Int, title: String, description: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            Modifier.size(36.dp).background(IceBlue, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icon), null, Modifier.size(17.dp), tint = Blue)
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Navy)
            Spacer(Modifier.height(2.dp))
            Text(description, fontSize = 12.5.sp, lineHeight = 18.sp, color = Slate)
        }
    }
}

@Composable
private fun BulletCard(lines: List<String>) {
    Column(
        Modifier
            .fillMaxWidth()
            .softCard(16.dp)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        lines.forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Text("•", fontSize = 14.sp, color = Blue)
                Text(line, fontSize = 13.5.sp, lineHeight = 21.sp, color = Navy)
            }
        }
    }
}

// ───────────────────────── Help and support ─────────────────────────

private data class Faq(val question: String, val answer: String)

private val Faqs = listOf(
    Faq(
        "What does SafeNetix read?",
        "Only text that Android lets it access, such as chat text shown on screen or message notifications, from supported apps like Roblox. It does this only after you turn it on and Android has your permission."
    ),
    Faq(
        "Does an alert mean my child is in danger?",
        "No. An alert points to a pattern that may deserve your attention. It is not a final judgment, and SafeNetix never labels a person as a confirmed predator."
    ),
    Faq(
        "Which languages does it understand?",
        "English, Roman Urdu, and chats that mix both. Roman Urdu spelling varies a lot, so SafeNetix looks at meaning and context, not just keywords."
    ),
    Faq(
        "How do I stop monitoring?",
        "Open Settings, then Monitoring permissions, and turn features off. You can also withdraw consent in Consent settings, or remove permissions in Android's own settings."
    )
)

@Composable
fun HelpScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var openIndex by rememberSaveable { mutableStateOf(-1) }

    SubScreen(
        title = "Help and support",
        subtitle = "Answers to common questions, and a way to reach us.",
        onBack = onBack
    ) {
        SectionTitle("Frequently asked questions")
        GroupCard {
            Faqs.forEachIndexed { index, faq ->
                val open = openIndex == index
                if (index > 0) HorizontalDivider(Modifier.padding(start = 16.dp), color = HairlineColor)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable { openIndex = if (open) -1 else index }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            faq.question,
                            modifier = Modifier.weight(1f),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 20.sp,
                            color = Navy
                        )
                        Icon(
                            painterResource(R.drawable.ic_chevron_right),
                            null,
                            Modifier.rotate(if (open) 90f else 0f),
                            tint = Color(0xFFC0CCDA)
                        )
                    }
                    AnimatedVisibility(visible = open) {
                        Text(
                            faq.answer,
                            modifier = Modifier.padding(top = 8.dp),
                            fontSize = 13.sp,
                            lineHeight = 21.sp,
                            color = Slate
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        SectionTitle("Still need help?")
        Column(
            Modifier
                .fillMaxWidth()
                .softCard(16.dp)
                .padding(18.dp)
        ) {
            Text("Contact support", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Navy)
            Spacer(Modifier.height(4.dp))
            Text(
                "Send us a message and we'll get back to you.",
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = Slate
            )
            Spacer(Modifier.height(14.dp))
            OutlineAction("Email support", {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:$SupportEmail")
                            putExtra(Intent.EXTRA_SUBJECT, "SafeNetix support")
                        }
                    )
                }
            })
        }
    }
}

// ───────────────────────── About SafeNetix ─────────────────────────

@Composable
fun AboutScreen(onBack: () -> Unit) {
    SubScreen(title = "About SafeNetix", onBack = onBack) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(64.dp).background(Navy, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_shield_check), null, Modifier.size(34.dp), tint = Color.Unspecified)
            }
            Spacer(Modifier.height(14.dp))
            Text("SafeNetix", fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp, color = Navy)
            Spacer(Modifier.height(4.dp))
            Text("Version 1.0.0", fontSize = 13.sp, color = Slate)
            Spacer(Modifier.height(2.dp))
            Text("A supportive layer of online safety", fontSize = 13.sp, color = Slate)
        }

        Spacer(Modifier.height(28.dp))

        SectionTitle("About the project")
        BulletCard(
            listOf(
                "SafeNetix helps parents notice potential online-safety concerns in their child's conversations, starting with Roblox.",
                "It understands English, Urdu and Roman Urdu chats.",
            )
        )

        Spacer(Modifier.height(24.dp))

        SectionTitle("Supporting the UN SDGs")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Good Health and Well-Being", IceBlue, Blue, fontSize = 12.sp, hPad = 12.dp, vPad = 5.dp)
            Pill("Industry, Innovation and Infrastructure", IceBlue, Blue, fontSize = 12.sp, hPad = 12.dp, vPad = 5.dp)
            Pill("Peace, Justice and Strong Institutions", IceBlue, Blue, fontSize = 12.sp, hPad = 12.dp, vPad = 5.dp)
        }

    }
}