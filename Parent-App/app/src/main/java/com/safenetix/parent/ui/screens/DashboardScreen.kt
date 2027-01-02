package com.safenetix.parent.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*

@Composable
private fun ToolCard(icon: Int, title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .heightIn(min = 112.dp)
            .softCard(16.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 14.dp)
    ) {
        Box(
            Modifier.size(34.dp).background(IceBlue, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icon), null, Modifier.size(18.dp), tint = Color.Unspecified)
        }
        Spacer(Modifier.height(11.dp))
        Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Navy)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, fontSize = 11.5.sp, lineHeight = 16.sp, color = Slate)
    }
}

@Composable
fun DashboardScreen(
    children: List<Child>,
    selectedChild: Child?,
    alerts: List<AlertItem>,
    reviewedIds: List<Int>,
    onSelectChild: (Int) -> Unit,
    onNavChange: (NavTab) -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenAlert: (Int) -> Unit,
    onAddChild: () -> Unit,
    onManageChildren: () -> Unit,
    onLinkDevice: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    // Unreviewed alerts for the selected child, most serious first
    val pending = alerts
        .filter { it.id !in reviewedIds }
        .sortedByDescending { it.level.ordinal }
    val severeCount = pending.count { it.level == RiskLevel.Severe }
    val highCount = pending.count { it.level == RiskLevel.High }
    val mediumCount = pending.count { it.level == RiskLevel.Medium }
    val top = pending.firstOrNull()

    var menuOpen by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            // Header
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Good evening", fontSize = 13.sp, color = Slate)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Family safety",
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 30.sp,
                        letterSpacing = (-0.55).sp,
                        color = Navy
                    )
                    Spacer(Modifier.height(5.dp))
                    Text("Your family’s online-safety overview", fontSize = 13.5.sp, lineHeight = 20.sp, color = Slate)
                }
                Row(
                    Modifier.padding(start = 16.dp, top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .softCard(13.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .clickable(onClick = onOpenAlerts),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(R.drawable.ic_nav_alerts), "Open alerts", Modifier.size(19.dp), tint = Navy)
                    }
                    Box(
                        Modifier
                            .size(42.dp)
                            .shadow(4.dp, RoundedCornerShape(13.dp))
                            .clip(RoundedCornerShape(13.dp))
                            .background(Navy)
                            .clickable { onNavChange(NavTab.Settings) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("P", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = White)
                    }
                }
            }

            if (selectedChild == null) {
                // No child yet
                Column(
                    Modifier
                        .fillMaxWidth()
                        .softCard(20.dp)
                        .padding(20.dp)
                ) {
                    Text("Add your first child", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Navy)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Create a child profile and link their phone to start receiving safety alerts.",
                        fontSize = 13.5.sp,
                        lineHeight = 21.sp,
                        color = Slate
                    )
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton("Add child", onAddChild)
                }
            } else {
                // Child selector with a switcher menu
                Box(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .softCard(16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { menuOpen = true }
                            .padding(horizontal = 15.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SmallChildAvatar(selectedChild, 34.dp)
                            Column {
                                Text("Selected child", fontSize = 11.sp, letterSpacing = 0.2.sp, color = Slate)
                                Text(
                                    selectedChild.nickname,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Navy,
                                    maxLines = 1
                                )
                            }
                        }
                        Icon(painterResource(R.drawable.ic_chevron_down), null, tint = Color.Unspecified)
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        modifier = Modifier.background(White)
                    ) {
                        children.forEach { c ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        c.nickname,
                                        fontWeight = if (c.id == selectedChild.id) FontWeight.SemiBold else FontWeight.Normal,
                                        color = Navy
                                    )
                                },
                                onClick = {
                                    menuOpen = false
                                    onSelectChild(c.id)
                                }
                            )
                        }
                        HorizontalDivider(color = DividerColor)
                        DropdownMenuItem(
                            text = { Text("Add a child", color = Blue) },
                            onClick = {
                                menuOpen = false
                                onAddChild()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Manage profiles", color = Blue) },
                            onClick = {
                                menuOpen = false
                                onManageChildren()
                            }
                        )
                    }
                }

                // Device not linked yet
                if (!selectedChild.deviceLinked) {
                    Spacer(Modifier.height(12.dp))
                    WarningBanner("${selectedChild.nickname}'s phone isn't linked yet, so SafeNetix can't check any chats.")
                    Spacer(Modifier.height(8.dp))
                    OutlineAction("Link ${selectedChild.nickname}'s phone", onLinkDevice)
                }
                if (selectedChild.deviceLinked && !selectedChild.consentGranted) {
                    Spacer(Modifier.height(12.dp))
                    WarningBanner("Consent is withdrawn for ${selectedChild.nickname}, so monitoring is off.")
                } else if (selectedChild.deviceLinked && !selectedChild.monitoringActive) {
                    Spacer(Modifier.height(12.dp))
                    WarningBanner("Monitoring is paused for ${selectedChild.nickname}.")
                }
                Spacer(Modifier.height(18.dp))

                // Safety overview card
                Box(
                    Modifier
                        .fillMaxWidth()
                        .shadow(6.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(Navy)
                ) {
                    Box(
                        Modifier
                            .size(150.dp)
                            .align(Alignment.TopEnd)
                            .offset(x = 42.dp, y = (-54).dp)
                            .background(White.copy(alpha = 0.04f), CircleShape)
                    )
                    Column(Modifier.padding(20.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.size(32.dp).background(White.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(painterResource(R.drawable.ic_safety_shield), null, tint = Color.Unspecified)
                                }
                                Text("Safety overview", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = White)
                            }
                            Pill(
                                "Sample data",
                                background = White.copy(alpha = 0.10f),
                                textColor = White.copy(alpha = 0.72f),
                                fontSize = 10.5.sp,
                                vPad = 4.dp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            if (pending.isEmpty()) "All caught up"
                            else "${pending.size} ${if (pending.size == 1) "item" else "items"} to review",
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 30.sp,
                            letterSpacing = (-0.45).sp,
                            color = White
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            if (pending.isEmpty()) "No new alerts for ${selectedChild.nickname}"
                            else "$severeCount severe · $highCount high · $mediumCount medium",
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = White.copy(alpha = 0.72f)
                        )
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = onOpenAlerts,
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Navy)
                        ) {
                            Text("View alerts", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                // Priority item
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "What needs my attention?",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.25).sp,
                        color = Navy
                    )
                    Text(
                        "See all",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Blue,
                        modifier = Modifier
                            .clickable(onClick = onOpenAlerts)
                            .padding(start = 8.dp, top = 6.dp, bottom = 6.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                if (top != null) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .softCard(17.dp)
                            .padding(16.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(top.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                                Spacer(Modifier.height(5.dp))
                                Text(top.summary, fontSize = 13.sp, lineHeight = 19.sp, color = Slate)
                            }
                            Pill(
                                top.level.label,
                                background = top.level.bg,
                                textColor = top.level.text,
                                vPad = 4.dp,
                                borderColor = top.level.dot.copy(alpha = 0.3f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = DividerColor)
                        Spacer(Modifier.height(11.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${top.sourceApp} · ${top.time}", fontSize = 11.5.sp, color = Grey)
                            Box(
                                Modifier
                                    .heightIn(min = 34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Background)
                                    .border(1.dp, FieldBorder, RoundedCornerShape(10.dp))
                                    .clickable { onOpenAlert(top.id) }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Review alert", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                            }
                        }
                    }
                } else {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .softCard(17.dp)
                            .padding(16.dp)
                    ) {
                        Text("Nothing needs your attention", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                        Spacer(Modifier.height(5.dp))
                        Text("New risk alerts will show up here.", fontSize = 13.sp, lineHeight = 19.sp, color = Slate)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Safety tools
            Text(
                "Your safety tools",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.25).sp,
                color = Navy
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ToolCard(R.drawable.ic_set_addchild, "Child profiles", "Manage and link phones", Modifier.weight(1f), onManageChildren)
                ToolCard(R.drawable.ic_tool_privacy, "Privacy & consent", "Review your controls", Modifier.weight(1f), onOpenPrivacy)
            }

            Spacer(Modifier.height(28.dp))
        }

        BottomNav(active = NavTab.Home, onChange = onNavChange)
    }
}