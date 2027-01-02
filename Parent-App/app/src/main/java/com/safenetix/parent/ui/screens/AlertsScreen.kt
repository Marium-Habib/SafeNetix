package com.safenetix.parent.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*

enum class AlertFilter(val label: String) {
    All("All"),
    Severe("Severe"),
    High("High"),
    Medium("Medium"),
    Reviewed("Reviewed"),
    Saved("Saved")
}

@Composable
private fun AlertCard(
    alert: AlertItem,
    reviewed: Boolean,
    saved: Boolean,
    read: Boolean
) {
    // A reviewed alert is shown in green, whatever its original level was
    val cfg = if (reviewed) RiskLevel.Low else alert.level
    Row(
        Modifier
            .fillMaxWidth()
            .softCard(16.dp)
            .padding(16.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            Modifier
                .width(3.dp)
                .fillMaxHeight()
                .defaultMinSize(minHeight = 52.dp)
                .background(cfg.dot, RoundedCornerShape(3.dp))
        )
        Column(Modifier.weight(1f)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pill(if (reviewed) "Reviewed" else alert.level.label, cfg.bg, cfg.text)
                    if (saved) Pill("Saved", IceBlue, Blue)
                    if (!read) Pill("Unread", IceBlue, Blue)
                }
                Text(alert.time, fontSize = 11.sp, color = Grey, maxLines = 1)
            }
            Spacer(Modifier.height(6.dp))
            Text(alert.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, color = Navy)
            Text(
                "Risk Score: ${alert.riskScore}/100",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Navy
            )
            Spacer(Modifier.height(5.dp))
            Text(alert.summary, fontSize = 13.sp, lineHeight = 20.sp, color = Slate)
            Spacer(Modifier.height(8.dp))
            Text(
                "${alert.sourceApp} · ${alert.modality} · ${alert.language}",
                fontSize = 11.5.sp,
                color = Grey
            )
        }
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            null,
            Modifier.padding(top = 14.dp),
            tint = Color(0xFFC0CCDA)
        )
    }
}

@Composable
private fun EmptyState(title: String, message: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 40.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            Modifier.size(80.dp).background(IceBlue, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.ic_empty_shield), null, tint = Color.Unspecified)
        }
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp, color = Navy)
        Text(
            message,
            fontSize = 13.5.sp,
            lineHeight = 21.sp,
            color = Slate,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AlertsScreen(
    childName: String?,
    alerts: List<AlertItem>,
    reviewedIds: List<Int>,
    savedIds: List<Int>,
    readIds: List<Int>,
    onNavChange: (NavTab) -> Unit,
    onOpenDetail: (Int) -> Unit,
    onMarkAllRead: () -> Unit
) {
    var activeFilter by rememberSaveable { mutableStateOf(AlertFilter.All) }

    // Unreviewed first, and High before Medium
    val sorted = alerts.sortedWith(
        compareBy<AlertItem> { it.id in reviewedIds }.thenByDescending { it.level.ordinal }
    )
    val filtered = sorted.filter {
        when (activeFilter) {
            AlertFilter.All -> true
            AlertFilter.Severe -> it.level == RiskLevel.Severe
            AlertFilter.High -> it.level == RiskLevel.High
            AlertFilter.Medium -> it.level == RiskLevel.Medium
            AlertFilter.Reviewed -> it.id in reviewedIds
            AlertFilter.Saved -> it.id in savedIds
        }
    }
    val needsReview = alerts.count { it.id !in reviewedIds }

    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackButton(onClick = { onNavChange(NavTab.Home) })
            Text(
                "Mark all read",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Blue,
                modifier = Modifier
                    .clickable(onClick = onMarkAllRead)
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            )
        }

        // Title
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp)) {
            Text("Alerts", fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, color = Navy)
            Spacer(Modifier.height(6.dp))
            Text(
                if (childName != null) "Risk alerts and safety concerns for $childName."
                else "Add a child profile to start receiving alerts.",
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = Slate
            )
        }

        // Filter chips
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AlertFilter.values().forEach { f ->
                val isActive = f == activeFilter
                Box(
                    Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isActive) Navy else White)
                        .border(1.5.dp, if (isActive) Navy else FieldBorder, RoundedCornerShape(20.dp))
                        .clickable { activeFilter = f }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        f.label,
                        fontSize = 13.sp,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isActive) White else Slate
                    )
                }
            }
        }

        // Count row
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${filtered.size} ${if (filtered.size == 1) "item" else "items"}",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = Slate
            )
            if (activeFilter == AlertFilter.All && needsReview > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).background(Color(0xFFE8503A), CircleShape))
                    Text("$needsReview needs review", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = Color(0xFFE8503A))
                }
            }
        }

        // List
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            if (filtered.isNotEmpty()) {
                Column(Modifier.padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    filtered.forEach { alert ->
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenDetail(alert.id) }
                        ) {
                            AlertCard(
                                alert,
                                reviewed = alert.id in reviewedIds,
                                saved = alert.id in savedIds,
                                read = alert.id in readIds
                            )
                        }
                    }
                }
            } else when {
                childName == null -> EmptyState("No child profile yet", "Add a child profile to start receiving alerts.")
                activeFilter == AlertFilter.Reviewed -> EmptyState("Nothing reviewed yet", "Alerts you mark as reviewed will appear here.")
                activeFilter == AlertFilter.Saved -> EmptyState("Nothing saved", "Alerts you keep for later will appear here.")
                else -> EmptyState("No alerts", "When SafeNetix detects a risk, it will appear here.")
            }
        }

        BottomNav(active = NavTab.Alerts, onChange = onNavChange)
    }
}