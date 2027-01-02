//t has Monitoring permissions and Consent settings, both per child, plus a child picker that only shows up when you have two or more children//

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.ui.theme.*

/** Row of chips to switch between children. Hidden when there is only one child. */
@Composable
fun ChildPicker(children: List<Child>, selectedId: Int?, onSelect: (Int) -> Unit) {
    if (children.size < 2) return
    Row(
        Modifier
            .horizontalScroll(rememberScrollState())
            .padding(bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        children.forEach { c ->
            val active = c.id == selectedId
            Row(
                Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (active) Navy else White)
                    .border(1.5.dp, if (active) Navy else FieldBorder, RoundedCornerShape(20.dp))
                    .clickable { onSelect(c.id) }
                    .padding(start = 6.dp, end = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallChildAvatar(c, 28.dp)
                Text(
                    c.nickname,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (active) White else Slate,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = White,
        title = { Text(title, fontWeight = FontWeight.SemiBold, color = Navy) },
        text = { Text(text, color = Slate) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = Red, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Navy) }
        }
    )
}

// ───────────────────────── Monitoring permissions ─────────────────────────

@Composable
fun MonitoringPermissionsScreen(
    children: List<Child>,
    child: Child?,
    onSelectChild: (Int) -> Unit,
    onBack: () -> Unit,
    onSetMonitoring: (Int, Boolean) -> Unit,
    onSetMedia: (Int, Boolean) -> Unit,
    onGrantConsent: (Int) -> Unit,
    onLinkDevice: (Int) -> Unit,
    onOpenConsent: () -> Unit,
    onAddChild: () -> Unit
) {
    SubScreen(
        title = "Monitoring permissions",
        subtitle = "Choose what SafeNetix may check for each child. Nothing runs without consent.",
        onBack = onBack
    ) {
        ChildPicker(children, child?.id, onSelectChild)

        if (child == null) {
            InfoBanner("Add a child profile first, then choose what SafeNetix may check.")
            Spacer(Modifier.height(16.dp))
            PrimaryButton("Add a child", onAddChild)
        } else {
            // Device status
            SectionTitle("${child.nickname}'s phone")
            GroupCard {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Device status", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Platform: ${labelFor(PlatformOptions, child.platform)}",
                            fontSize = 12.5.sp,
                            color = Slate
                        )
                    }
                    if (child.deviceLinked) {
                        Pill("Linked", Color(0xFFE6F5EE), Color(0xFF1A7A4A))
                    } else {
                        Pill("Not linked", AmberLight, Color(0xFF9A6000))
                    }
                }
            }
            if (!child.deviceLinked) {
                Spacer(Modifier.height(10.dp))
                OutlineAction("Link ${child.nickname}'s phone", { onLinkDevice(child.id) })
            }

            Spacer(Modifier.height(24.dp))

            if (!child.consentGranted) {
                WarningBanner("Consent isn't given for ${child.nickname}. SafeNetix keeps monitoring off until you give it.")
                Spacer(Modifier.height(12.dp))
                PrimaryButton("Give consent for ${child.nickname}", { onGrantConsent(child.id) })
            } else {
                SectionTitle("Monitoring")
                ToggleGroup(
                    listOf(
                        ToggleItem(
                            "Monitoring active",
                            "Turn off to pause checking ${child.nickname}'s chats.",
                            child.monitoringActive
                        ) { onSetMonitoring(child.id, !child.monitoringActive) }
                    )
                )

                Spacer(Modifier.height(24.dp))

                SectionTitle("What SafeNetix checks")
                GroupCard {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Text chat", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "From ${labelFor(PlatformOptions, child.platform)}, in English, Roman Urdu, and mixed chats.",
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = Slate
                            )
                        }
                        Pill("Included", IceBlue, Blue)
                    }
                }
                Spacer(Modifier.height(12.dp))
                ToggleGroup(
                    listOf(
                        ToggleItem(
                            "Voice and video (experimental)",
                            "Also check voice and video chat where Android and the app allow it. Off by default.",
                            child.mediaCaptureAllowed
                        ) { onSetMedia(child.id, !child.mediaCaptureAllowed) }
                    )
                )
                if (child.mediaCaptureAllowed) {
                    Spacer(Modifier.height(12.dp))
                    WarningBanner("Voice and video analysis only work where Android and the app allow it, so they may not be available on every device.")
                }
            }

            Spacer(Modifier.height(20.dp))
            InfoBanner("Android permissions, such as Accessibility and notification access, are granted on ${child.nickname}'s phone when you link it.")
            Spacer(Modifier.height(20.dp))
            OutlineAction("Consent settings", onOpenConsent)
        }
    }
}

// ───────────────────────── Consent settings ─────────────────────────

@Composable
fun ConsentSettingsScreen(
    children: List<Child>,
    child: Child?,
    onSelectChild: (Int) -> Unit,
    onBack: () -> Unit,
    onReadPrivacy: () -> Unit,
    onGrant: (Int) -> Unit,
    onWithdraw: (Int) -> Unit,
    onDeleteChildData: (Int) -> Unit,
    onDeleteAccount: () -> Unit,
    onAddChild: () -> Unit
) {
    var confirm by remember { mutableStateOf("") }

    SubScreen(
        title = "Consent settings",
        subtitle = "Review consent for each child, or delete the data SafeNetix holds.",
        onBack = onBack
    ) {
        ChildPicker(children, child?.id, onSelectChild)

        if (child == null) {
            InfoBanner("No child profiles yet. Consent is saved for each child you add.")
            Spacer(Modifier.height(16.dp))
            PrimaryButton("Add a child", onAddChild)
        } else {
            SectionTitle("Consent for ${child.nickname}")
            GroupCard {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Parent or guardian consent", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "I am ${child.nickname}'s parent or authorized guardian.",
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = Slate
                        )
                    }
                    Pill(
                        if (child.consentGranted) "Granted" else "Withdrawn",
                        background = if (child.consentGranted) Color(0xFFE6F5EE) else AmberLight,
                        textColor = if (child.consentGranted) Color(0xFF1A7A4A) else Color(0xFF9A6000)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (child.consentGranted) {
                OutlineAction("Withdraw consent", { confirm = "withdraw" }, destructive = true)
            } else {
                PrimaryButton("Give consent again", { onGrant(child.id) })
            }

            Spacer(Modifier.height(24.dp))

            SectionTitle("What you agreed to")
            Column(
                Modifier
                    .fillMaxWidth()
                    .softCard(16.dp)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                listOf(
                    "SafeNetix gives supportive risk information. It does not replace your own judgment.",
                    "You choose which features are on, and you can change this at any time.",
                    "SafeNetix does not label anyone as a confirmed predator.",
                    "Information used is limited to what Android permits, with your consent."
                ).forEach { line ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Text("•", fontSize = 14.sp, color = Blue)
                        Text(line, fontSize = 13.5.sp, lineHeight = 21.sp, color = Navy)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlineAction("Read privacy information", onReadPrivacy)

            Spacer(Modifier.height(24.dp))

            SectionTitle("Delete data")
            Text(
                "Deleting ${child.nickname}'s data removes their alerts and review history from SafeNetix. This can't be undone.",
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = Slate
            )
            Spacer(Modifier.height(12.dp))
            OutlineAction("Delete ${child.nickname}'s data", { confirm = "child-data" }, destructive = true)
        }

        Spacer(Modifier.height(24.dp))

        SectionTitle("Your account")
        Text(
            "Deleting your account removes your profile, every child profile, and all alerts.",
            fontSize = 13.sp,
            lineHeight = 20.sp,
            color = Slate
        )
        Spacer(Modifier.height(12.dp))
        OutlineAction("Delete my account and all data", { confirm = "account" }, destructive = true)
    }

    when (confirm) {
        "withdraw" -> if (child != null) ConfirmDialog(
            title = "Withdraw consent for ${child.nickname}?",
            text = "SafeNetix will stop checking ${child.nickname}'s chats. You can give consent again at any time.",
            confirmLabel = "Withdraw",
            onConfirm = {
                confirm = ""
                onWithdraw(child.id)
            },
            onDismiss = { confirm = "" }
        )
        "child-data" -> if (child != null) ConfirmDialog(
            title = "Delete ${child.nickname}'s data?",
            text = "This deletes ${child.nickname}'s alerts and review history from SafeNetix. This can't be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                confirm = ""
                onDeleteChildData(child.id)
            },
            onDismiss = { confirm = "" }
        )
        "account" -> ConfirmDialog(
            title = "Delete your account?",
            text = "This deletes your account, all child profiles, and all alerts. This can't be undone.",
            confirmLabel = "Delete account",
            onConfirm = {
                confirm = ""
                onDeleteAccount()
            },
            onDismiss = { confirm = "" }
        )
    }
}