package com.safenetix.parent.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*

@Composable
fun WelcomeFeatureRow(icon: Int, title: String, subtitle: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(IceBlue, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icon), null, tint = Color.Unspecified)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Navy)
            Text(subtitle, fontSize = 13.sp, color = Slate, lineHeight = 18.sp)
        }
    }
}

@Composable
fun WelcomeScreen(onGetStarted: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            // Wordmark
            Row(
                modifier = Modifier.padding(top = 12.dp, bottom = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(Navy, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_shield_check), null, Modifier.size(20.dp), tint = Color.Unspecified)
                }
                Text("SafeNetix", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Navy, letterSpacing = (-0.5).sp)
            }

            // Hero tile
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(IceBlue)
            ) {
                Box(
                    Modifier
                        .size(220.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = 50.dp, y = (-50).dp)
                        .background(White.copy(alpha = 0.45f), CircleShape)
                )
                Box(
                    Modifier
                        .size(120.dp)
                        .align(Alignment.BottomStart)
                        .offset(x = 20.dp, y = 30.dp)
                        .background(Blue.copy(alpha = 0.06f), CircleShape)
                )
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .shadow(12.dp, RoundedCornerShape(20.dp))
                            .background(Navy, RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(R.drawable.ic_shield_check), null, Modifier.size(38.dp), tint = Color.Unspecified)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Privacy", "Alerts", "Safety").forEach { label ->
                            Box(
                                modifier = Modifier
                                    .shadow(3.dp, RoundedCornerShape(20.dp))
                                    .background(White, RoundedCornerShape(20.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Blue)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(36.dp))

            // Heading
            Text(
                "Your child's safety,\nmade easier",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 35.sp,
                letterSpacing = (-0.6).sp,
                color = Navy
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Understand potential online risks with clear, parent-friendly information.",
                fontSize = 15.sp,
                lineHeight = 24.sp,
                color = Slate
            )

            Spacer(Modifier.height(32.dp))

            // Feature card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(20.dp))
                    .background(White, RoundedCornerShape(20.dp))
                    .border(1.dp, IceBlue, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                WelcomeFeatureRow(R.drawable.ic_globe, "Multilingual analysis", "English and Roman Urdu")
                HorizontalDivider(Modifier.padding(start = 64.dp), color = IceBlue)
                WelcomeFeatureRow(R.drawable.ic_bell, "Understandable alerts", "Review potential concerns")
                HorizontalDivider(Modifier.padding(start = 64.dp), color = IceBlue)
                WelcomeFeatureRow(R.drawable.ic_shield_outline, "Privacy-aware setup", "Parent consent and controls")
            }

            Spacer(Modifier.height(32.dp))
        }

        // Bottom button area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Background)
        ) {
            HorizontalDivider(color = IceBlue)
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 12.dp)) {
                Button(
                    onClick = onGetStarted,
                    interactionSource = interaction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .scale(if (pressed) 0.985f else 1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (pressed) DeepNavy else Navy,
                        contentColor = White
                    )
                ) {
                    Text("Get Started", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    Icon(painterResource(R.drawable.ic_arrow_right), null, tint = Color.Unspecified)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "A supportive layer of online safety",
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 12.sp,
                    color = Slate,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}