package com.safenetix.parent.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*

private val PrivacySections = listOf(
    "Information the app uses" to "SafeNetix uses the profile details, language preferences, permissions, and safety-review information that a parent chooses to provide or enable.",
    "Why information is used" to "This information helps organize child profiles, analyze supported content, and present potential concerns in clear, parent-friendly language.",
    "Your parental controls" to "Parents can choose which available features are enabled. Reading this information does not automatically enable monitoring or grant additional permissions.",
    "Changing permissions" to "Permissions and privacy settings can be reviewed or changed later from Privacy Controls. Disabling a feature may change which safety information appears in the app."
)

@Composable
fun PrivacyInformationScreen(onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackButton(onBack, size = 44.dp, corner = 12.dp)
            Text("Parent consent", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Slate)
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 32.dp)
        ) {
            Box(
                Modifier.size(42.dp).background(Navy, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_shield_check), null, Modifier.size(23.dp), tint = Color.Unspecified)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Privacy information",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 31.sp,
                letterSpacing = (-0.5).sp,
                color = Navy
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "A clear overview of how information and parental controls work in SafeNetix.",
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = Slate
            )
            Spacer(Modifier.height(22.dp))

            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(White)
                    .border(1.dp, FieldBorder, RoundedCornerShape(20.dp))
            ) {
                PrivacySections.forEachIndexed { index, (title, body) ->
                    if (index > 0) {
                        HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = DividerColor)
                    }
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                        Text(
                            title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 20.sp,
                            letterSpacing = (-0.1).sp,
                            color = Navy
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(body, fontSize = 13.5.sp, lineHeight = 22.sp, color = Slate)
                    }
                }
            }
        }
    }
}