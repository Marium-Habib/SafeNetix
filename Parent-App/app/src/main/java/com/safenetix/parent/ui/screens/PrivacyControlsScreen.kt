package com.safenetix.parent.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*
import com.safenetix.parent.data.network.ParentPreferencesResponse
import com.safenetix.parent.data.network.ParentPreferencesUpdate

private data class SwitchRowData(
    val icon: Int,
    val label: String,
    val description: String,
    val on: Boolean,
    val onToggle: () -> Unit
)

private data class InfoRowData(val icon: Int, val label: String, val description: String)

@Composable
private fun SwitchRow(row: SwitchRowData) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(36.dp)
                .background(if (row.on) IceBlue else HairlineColor, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(row.icon),
                null,
                Modifier.size(17.dp),
                tint = if (row.on) Blue else Color(0xFFA0B0C0)
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                row.label,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (row.on) Navy else Grey
            )
            Spacer(Modifier.height(2.dp))
            Text(row.description, fontSize = 12.5.sp, lineHeight = 17.sp, color = Grey)
        }
        Toggle(row.on, row.onToggle)
    }
}

@Composable
private fun InfoLinkRow(row: InfoRowData) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(34.dp).background(IceBlue, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(row.icon), null, Modifier.size(16.dp), tint = Blue)
        }
        Column(Modifier.weight(1f)) {
            Text(row.label, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Navy)
            Text(row.description, fontSize = 12.sp, lineHeight = 17.sp, color = Grey)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), null, tint = Color(0xFFC0CCDA))
    }
}

@Composable
fun PrivacyControlsScreen(
    onBack: () -> Unit,
    preferences: ParentPreferencesResponse?,
    onLoad: () -> Unit,
    onSavePreferences: (ParentPreferencesUpdate) -> Unit
) {
    var alerts by rememberSaveable { mutableStateOf(preferences?.privacy_safety_alerts ?: true) }
    var multilingual by rememberSaveable { mutableStateOf(preferences?.privacy_multilingual_analysis ?: true) }
    var reminders by rememberSaveable { mutableStateOf(preferences?.privacy_review_reminders ?: true) }
    var summaries by rememberSaveable { mutableStateOf(preferences?.privacy_activity_summaries ?: false) }

    LaunchedEffect(Unit) {
        onLoad()
    }

    LaunchedEffect(preferences) {
        preferences?.let {
            alerts = it.privacy_safety_alerts
            multilingual = it.privacy_multilingual_analysis
            reminders = it.privacy_review_reminders
            summaries = it.privacy_activity_summaries
        }
    }

    val anyOff = !alerts || !multilingual || !reminders || !summaries
    val warningAlpha by animateFloatAsState(if (anyOff) 1f else 0f, label = "warning")

    val switchRows = listOf(
        SwitchRowData(R.drawable.ic_nav_alerts, "Safety alerts", "Receive notifications about potential concerns.", alerts) { alerts = !alerts },
        SwitchRowData(R.drawable.ic_globe, "Multilingual analysis", "Support English and Roman Urdu content.", multilingual) { multilingual = !multilingual },
        SwitchRowData(R.drawable.ic_set_clock, "Review reminders", "Receive reminders to review pending items.", reminders) { reminders = !reminders },
        SwitchRowData(R.drawable.ic_set_display, "Activity summaries", "Show summarized safety information.", summaries) { summaries = !summaries }
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp)) {
            BackButton(onBack, size = 44.dp, corner = 12.dp)
        }

        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 22.dp)) {
            Text("Privacy controls", fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, color = Navy)
            Spacer(Modifier.height(6.dp))
            Text(
                "Choose what is enabled and review your permissions.",
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = Slate
            )
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            // Info card
            Row(
                Modifier
                    .fillMaxWidth()
                    .softCard(16.dp)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    Modifier.size(36.dp).background(IceBlue, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_controls_shield), null, tint = Color.Unspecified)
                }
                Column {
                    Text("Your controls", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "You can review, change, or disable available features. Settings may affect the information shown in the parent dashboard.",
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = Slate
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            SectionTitle("Feature controls")
            GroupCard {
                switchRows.forEachIndexed { i, row ->
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 64.dp), color = HairlineColor)
                    SwitchRow(row)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Warning (fades in when any feature is off)
            Row(
                Modifier
                    .fillMaxWidth()
                    .alpha(warningAlpha)
                    .background(Color(0xFFFFFBF0), RoundedCornerShape(14.dp))
                    .border(1.5.dp, Color(0xFFF0D9A8), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    painterResource(R.drawable.ic_warning_amber),
                    null,
                    Modifier.padding(top = 1.dp).size(16.dp),
                    tint = Color.Unspecified
                )
                Text(
                    "Disabling a feature may reduce the safety information available in the app.",
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = Color(0xFF9A6000)
                )

            }

            // Save Privacy Settings
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Background)
            ) {
                HorizontalDivider(color = IceBlue)

                Column(
                    Modifier.padding(
                        start = 24.dp,
                        end = 24.dp,
                        top = 14.dp,
                        bottom = 12.dp
                    )
                ) {
                    PrimaryButton(
                        text = "Save privacy settings",
                        onClick = {
                            onSavePreferences(
                                ParentPreferencesUpdate(
                                    privacy_safety_alerts = alerts,
                                    privacy_multilingual_analysis = multilingual,
                                    privacy_review_reminders = reminders,
                                    privacy_activity_summaries = summaries
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}

