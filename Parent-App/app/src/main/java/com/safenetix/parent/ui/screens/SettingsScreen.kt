package com.safenetix.parent.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*

private data class SettingsRowData(
    val icon: Int,
    val label: String,
    val description: String? = null,
    val destructive: Boolean = false,
    val tag: String? = null,
    val onPress: (() -> Unit)? = null
)

private data class SettingsSectionData(val title: String, val rows: List<SettingsRowData>)

@Composable
private fun SettingsItem(row: SettingsRowData) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { row.onPress?.invoke() }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(34.dp)
                .background(if (row.destructive) Color(0xFFFDECEA) else IceBlue, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(row.icon),
                null,
                Modifier.size(17.dp),
                tint = if (row.destructive) Red else Blue
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                row.label,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (row.destructive) Red else Navy
            )
            if (row.description != null) {
                Text(row.description, fontSize = 12.sp, lineHeight = 17.sp, color = Grey)
            }
        }
        if (row.tag != null) {
            Pill(row.tag, IceBlue, Blue, hPad = 8.dp)
        }
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            null,
            tint = if (row.destructive) Red else Color(0xFFC0CCDA)
        )
    }
}

@Composable
private fun SettingsSectionCard(section: SettingsSectionData) {
    Column(Modifier.padding(bottom = 24.dp)) {
        SectionTitle(section.title)
        GroupCard {
            section.rows.forEachIndexed { i, row ->
                if (i > 0) HorizontalDivider(Modifier.padding(start = 62.dp), color = HairlineColor)
                SettingsItem(row)
            }
        }
    }
}

@Composable
fun SettingsScreen(
    parentName: String,
    parentEmail: String,
    onNavChange: (NavTab) -> Unit,
    onOpen: (String) -> Unit,
    onSignOut: () -> Unit,
    childCount: Int = 1
) {
    val sections = listOf(
        SettingsSectionData(
            "Account",
            listOf(
                SettingsRowData(R.drawable.ic_set_person, "Parent account", parentEmail, onPress = { onOpen("account") }),
                SettingsRowData(R.drawable.ic_set_lock, "Change password", "Update your account password", onPress = { onOpen("change-password") }),
                SettingsRowData(R.drawable.ic_set_signout, "Sign out", destructive = true, onPress = onSignOut)
            )
        ),
        SettingsSectionData(
            "Preferences",
            listOf(
                SettingsRowData(R.drawable.ic_nav_alerts, "Notification preferences", "Control when you receive alerts", onPress = { onOpen("notification-preferences") }),
                SettingsRowData(R.drawable.ic_set_display, "Alert display preferences", "Choose how alerts are shown", onPress = { onOpen("alert-display") })
            )
        ),
        SettingsSectionData(
            "Child safety",
            listOf(
                SettingsRowData(R.drawable.ic_set_addchild, "Child profiles", "Manage profiles you've set up", onPress = { onOpen("profile") }),
                SettingsRowData(R.drawable.ic_tool_privacy, "Monitoring permissions", "Review and adjust what's enabled", onPress = { onOpen("monitoring-permissions") }),
            )
        ),
        SettingsSectionData(
            "Privacy and support",
            listOf(
                SettingsRowData(R.drawable.ic_set_lockbox, "Privacy information", "How your data is used", onPress = { onOpen("privacy") }),
                SettingsRowData(R.drawable.ic_tool_privacy, "Consent settings", "Review or update your consent", onPress = { onOpen("consent-settings") }),
                SettingsRowData(R.drawable.ic_set_help, "Help and support", "FAQs and contact options", onPress = { onOpen("help") }),
                SettingsRowData(R.drawable.ic_set_about, "About SafeNetix", "Version, legal, and open source", onPress = { onOpen("about") })
            )
        )
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
    ) {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 20.dp)) {
            Text("Settings", fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, color = Navy)
            Spacer(Modifier.height(5.dp))
            Text("Manage your account, preferences, and controls.", fontSize = 14.sp, lineHeight = 21.sp, color = Slate)
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(Navy)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(48.dp).background(White.copy(alpha = 0.15f), RoundedCornerShape(15.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        parentName.trim().take(1).ifEmpty { "P" }.uppercase(),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = White
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(parentName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = White, maxLines = 1)
                    Spacer(Modifier.height(2.dp))
                    Text(parentEmail, fontSize = 12.5.sp, color = White.copy(alpha = 0.6f), maxLines = 1)
                }
                Pill(
                    "$childCount child ${if (childCount == 1) "profile" else "profiles"}",
                    background = White.copy(alpha = 0.12f),
                    textColor = White.copy(alpha = 0.75f),
                    hPad = 8.dp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(24.dp))

            sections.forEach { SettingsSectionCard(it) }

            Text(
                "SafeNetix · Version 1.0.0\nA supportive layer of online safety",
                modifier = Modifier.fillMaxWidth().padding(bottom = 28.dp),
                fontSize = 12.sp,
                lineHeight = 19.sp,
                color = Color(0xFFA0B0C0),
                textAlign = TextAlign.Center
            )
        }

        BottomNav(active = NavTab.Settings, onChange = onNavChange)
    }
}