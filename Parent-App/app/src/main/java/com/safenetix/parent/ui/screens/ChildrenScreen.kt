package com.safenetix.parent.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.ui.theme.*

@Composable
fun SmallChildAvatar(child: Child, size: Dp = 40.dp) {
    val p = AvatarPalettes[child.avatarIndex]
    Box(
        Modifier.size(size).background(p.bg, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            child.nickname.trim().take(1).uppercase(),
            fontSize = (size.value * 0.42f).sp,
            fontWeight = FontWeight.Bold,
            color = p.mark
        )
    }
}

@Composable
private fun ActionText(text: String, onClick: () -> Unit) {
    Text(
        text,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = Blue,
        modifier = Modifier.clickable(onClick = onClick).padding(vertical = 4.dp)
    )
}

@Composable
fun ChildrenScreen(
    children: List<Child>,
    selectedId: Int?,
    onBack: () -> Unit,
    onNavChange: (NavTab) -> Unit,
    onSelect: (Int) -> Unit,
    onEdit: (Int) -> Unit,
    onLink: (Int) -> Unit,
    onAdd: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 10.dp)) {
            BackButton(onBack)
        }

        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 20.dp)) {
            Text("Child profiles", fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, color = Navy)
            Spacer(Modifier.height(6.dp))
            Text(
                "Add children, switch between them, and link their phones.",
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
            if (children.isEmpty()) {
                InfoBanner("No child profiles yet. Add one to start receiving alerts.")
            } else {
                GroupCard {
                    children.forEachIndexed { i, child ->
                        if (i > 0) HorizontalDivider(Modifier.padding(start = 74.dp), color = HairlineColor)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(child.id) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            SmallChildAvatar(child, 44.dp)
                            Column(Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        child.nickname,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Navy,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (child.id == selectedId) Pill("Active", IceBlue, Blue, hPad = 8.dp)
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "${labelFor(AgeRangeOptions, child.ageRange)} · ${labelFor(LanguageOptions, child.language)} · ${labelFor(PlatformOptions, child.platform)}",
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = Slate
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "Child ID: ${child.id}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Blue
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ActionText("Edit") { onEdit(child.id) }
                                    if (child.deviceLinked) {
                                        Pill("Device linked", Color(0xFFE6F5EE), Color(0xFF1A7A4A), hPad = 8.dp)
                                    } else {
                                        ActionText("Link device") { onLink(child.id) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            PrimaryButton(if (children.isEmpty()) "Add your first child" else "Add another child", onAdd)
            Spacer(Modifier.height(28.dp))
        }

        BottomNav(active = NavTab.Child, onChange = onNavChange)
    }
}