
package com.safenetix.parent.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.ui.theme.*

@Composable
fun ParentConsentScreen(
    onBack: () -> Unit,
    onAccept: () -> Unit,
    isSubmitting: Boolean,
    errorMessage: String?
) {
    var hasReviewed by remember { mutableStateOf(false) }
    val canAccept = hasReviewed && !isSubmitting

    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackButton(onBack, size = 44.dp, corner = 12.dp)

            Spacer(Modifier.width(12.dp))

            Text(
                "Parent consent",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Navy
            )
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Text(
                "Review and accept",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Navy
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "Please review how SafeNetix processes information before enabling parent-account consent.",
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = Slate
            )

            Spacer(Modifier.height(20.dp))

            Column(
                Modifier
                    .fillMaxWidth()
                    .background(White, RoundedCornerShape(18.dp))
                    .border(1.dp, FieldBorder, RoundedCornerShape(18.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                ConsentDisclosureSection(
                    "Communication analysis",
                    "When supported communication content is submitted for analysis, SafeNetix sends that content to its backend for safety analysis. Text analysis may use an AI service."
                )

                ConsentDisclosureSection(
                    "Risk results and alerts",
                    "The analysis may produce a risk score, category, explanation and detected indicators. These results may be stored and displayed to the parent as safety alerts."
                )

                ConsentDisclosureSection(
                    "Information processing",
                    "SafeNetix processes account and child-profile information, enabled permissions, and submitted communication content to provide its safety features."
                )

                ConsentDisclosureSection(
                    "Monitoring and media permissions",
                    "Parent consent does not automatically activate child monitoring, microphone access, camera access or media capture. These permissions are controlled separately."
                )

                ConsentDisclosureSection(
                    "Your choices",
                    "You can manage available privacy and monitoring controls in the app. Disabling a feature may stop the related collection or processing. Previously stored information may not automatically be deleted."
                )
            }

            Spacer(Modifier.height(20.dp))

            Row(
                Modifier
                    .fillMaxWidth()
                    .background(White, RoundedCornerShape(16.dp))
                    .border(1.dp, FieldBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Checkbox(
                    checked = hasReviewed,
                    onCheckedChange = { hasReviewed = it },
                    enabled = !isSubmitting
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    "I have read and understood the information above, and I agree to this processing for SafeNetix safety features.",
                    modifier = Modifier.padding(top = 10.dp),
                    fontSize = 13.5.sp,
                    lineHeight = 21.sp,
                    color = Navy
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    errorMessage,
                    color = Color.Red,
                    fontSize = 13.sp
                )
            }

            Spacer(Modifier.height(20.dp))
        }

        Button(
            onClick = onAccept,
            enabled = canAccept,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Navy
            )
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(21.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    "Accept and continue",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ConsentDisclosureSection(
    title: String,
    description: String
) {
    Column {
        Text(
            title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = Navy
        )

        Spacer(Modifier.height(6.dp))

        Text(
            description,
            fontSize = 13.5.sp,
            lineHeight = 21.sp,
            color = Slate
        )
    }
}
