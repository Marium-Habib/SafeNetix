package com.safenetix.parent.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.ui.theme.*
import com.safenetix.parent.data.network.ParentPreferencesResponse
import com.safenetix.parent.data.network.ParentPreferencesUpdate

private data class PrefRow(val label: String, val on: Boolean, val onToggle: () -> Unit)

@Composable
private fun TimeField(
    label: String,
    value: String,
    enabled: Boolean,
    modifier: Modifier,
    onChange: (String) -> Unit
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(12.dp)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (enabled) Navy else Grey)
        Box(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(shape)
                .background(if (enabled) White else Background)
                .border(1.5.dp, if (enabled) FieldBorder else Color(0xFFE7EDF3), shape)
                .clickable(enabled = enabled) {
                    val (h, m) = value.split(":").map { it.toInt() }
                    TimePickerDialog(
                        context,
                        { _, hour, minute -> onChange("%02d:%02d".format(hour, minute)) },
                        h, m, true
                    ).show()
                }
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (enabled) Navy else Grey)
        }
    }
}

@Composable
fun NotificationPreferencesScreen(
    onBack: () -> Unit,
    onSave: () -> Unit,
    preferences: ParentPreferencesResponse? = null,
    onLoad: () -> Unit = {},
    onSavePreferences: (ParentPreferencesUpdate) -> Unit = {}
) {
    var concerns by rememberSaveable { mutableStateOf(true) }
    var reminders by rememberSaveable { mutableStateOf(true) }
    var privacy by rememberSaveable { mutableStateOf(true) }
    var updates by rememberSaveable { mutableStateOf(false) }
    var quietHours by rememberSaveable { mutableStateOf(false) }
    var startTime by rememberSaveable { mutableStateOf("22:00") }
    var endTime by rememberSaveable { mutableStateOf("07:00") }

    LaunchedEffect(Unit) {
        onLoad()
    }

    LaunchedEffect(preferences) {
        preferences?.let {
            concerns = it.notify_potential_concerns
            reminders = it.notify_review_reminders
            privacy = it.notify_privacy_changes
            updates = it.notify_product_updates
            quietHours = it.quiet_hours_enabled

            startTime = it.quiet_hours_start.split(":").take(2).joinToString(":")
            endTime = it.quiet_hours_end.split(":").take(2).joinToString(":")
        }
    }

    val rows = listOf(
        PrefRow("Potential concerns", concerns) { concerns = !concerns },
        PrefRow("Review reminders", reminders) { reminders = !reminders },
        PrefRow("Privacy or permission changes", privacy) { privacy = !privacy },
        PrefRow("Product updates", updates) { updates = !updates }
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
            Text(
                "Notification preferences",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 31.sp,
                letterSpacing = (-0.5).sp,
                color = Navy
            )
            Spacer(Modifier.height(7.dp))
            Text(
                "Choose when SafeNetix should notify you about review items.",
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = Slate
            )
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            SectionTitle("Notifications")
            GroupCard {
                rows.forEachIndexed { index, row ->
                    if (index > 0) HorizontalDivider(Modifier.padding(start = 16.dp), color = HairlineColor)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            row.label,
                            modifier = Modifier.weight(1f),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 20.sp,
                            color = Navy
                        )
                        Toggle(row.on, row.onToggle)
                    }
                }
            }

            Spacer(Modifier.height(26.dp))

            SectionTitle("Quiet hours")
            Column(
                Modifier
                    .fillMaxWidth()
                    .softCard(16.dp)
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text("Quiet hours", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Pause non-urgent notifications during selected times.",
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = Slate
                        )
                    }
                    Toggle(quietHours) { quietHours = !quietHours }
                }
                Spacer(Modifier.height(18.dp))
                HorizontalDivider(color = DividerColor)
                Spacer(Modifier.height(17.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TimeField("Start time", startTime, quietHours, Modifier.weight(1f)) { startTime = it }
                    TimeField("End time", endTime, quietHours, Modifier.weight(1f)) { endTime = it }
                }
            }

            Spacer(Modifier.height(28.dp))
        }

        Column(Modifier.fillMaxWidth().background(Background)) {
            HorizontalDivider(color = IceBlue)
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 12.dp)) {
                PrimaryButton(
                    text = "Save preferences",
                    onClick = {
                        onSavePreferences(
                            ParentPreferencesUpdate(
                                notify_potential_concerns = concerns,
                                notify_review_reminders = reminders,
                                notify_privacy_changes = privacy,
                                notify_product_updates = updates,
                                quiet_hours_enabled = quietHours,
                                quiet_hours_start = startTime,
                                quiet_hours_end = endTime
                            )
                        )
                    }
                )
            }
        }
    }
}