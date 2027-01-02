package com.safenetix.parent.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*

@Composable
private fun ControlRow(icon: Int, title: String, description: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.size(36.dp).background(IceBlue, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icon), null, tint = Color.Unspecified)
        }
        Column(Modifier.padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Navy)
            Text(description, fontSize = 13.sp, lineHeight = 19.sp, color = Slate)
        }
    }
}

@Composable
fun ConsentScreen(
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onReadPrivacy: () -> Unit,
    isGuardian: Boolean,
    hasReviewed: Boolean,
    onGuardianChange: () -> Unit,
    onReviewedChange: () -> Unit
) {
    val canContinue = isGuardian && hasReviewed

    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            BackButton(onBack, size = 44.dp, corner = 12.dp)
            Column(Modifier.weight(1f)) {
                Row(
                    Modifier.padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(34.dp).background(IceBlue, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(R.drawable.ic_shield_check), null, Modifier.size(20.dp), tint = Color.Unspecified)
                    }
                    Text(
                        "Set up safely",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.45).sp,
                        color = Navy
                    )
                }
                Text(
                    "Review how SafeNetix uses information before continuing.",
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = Slate
                )
            }
        }

        // Scroll area
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            // Main privacy card
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(White, RoundedCornerShape(20.dp))
                    .border(1.dp, FieldBorder, RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(44.dp).background(IceBlue, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(R.drawable.ic_consent_shield), null, tint = Color.Unspecified)
                    }
                    Text(
                        "Parent consent and privacy",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                        color = Navy
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "SafeNetix is designed to help parents review potential online risks. Review the information permissions and controls before enabling monitoring features.",
                    fontSize = 13.5.sp,
                    lineHeight = 22.sp,
                    color = Slate
                )
                Spacer(Modifier.height(20.dp))
                HorizontalDivider(color = DividerColor)
                Spacer(Modifier.height(18.dp))
                Text(
                    "WHAT YOU CONTROL",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    color = Slate
                )
                Spacer(Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    ControlRow(R.drawable.ic_control_check, "Parent permissions", "Choose which features are enabled.")
                    ControlRow(R.drawable.ic_control_card, "Information access", "Review what information the app can use.")
                    ControlRow(R.drawable.ic_control_shield, "Privacy settings", "Change permissions or disable features later.")
                }
            }

            Spacer(Modifier.height(20.dp))

            // Consent checkboxes
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(White, RoundedCornerShape(16.dp))
                    .border(1.5.dp, FieldBorder, RoundedCornerShape(16.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ConsentCheckbox(isGuardian, onGuardianChange, "I am the child’s parent or authorized guardian.")
                HorizontalDivider(color = DividerColor)
                ConsentCheckbox(
                    hasReviewed,
                    onReviewedChange,
                    "I have reviewed the privacy information and understand the available controls."
                )
            }

            Spacer(Modifier.height(24.dp))
        }

        BottomActionBar(
            buttonText = "Continue",
            enabled = canContinue,
            onButtonClick = onContinue,
            linkText = "Read privacy information",
            onLinkClick = onReadPrivacy
        )
    }
}