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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*

@Composable
private fun ChildAvatar(palette: AvatarPalette, initial: String) {
    Box(
        Modifier
            .size(96.dp)
            .shadow(6.dp, CircleShape)
            .background(palette.bg, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (initial.isNotEmpty()) {
            Text(initial.uppercase(), fontSize = 36.sp, fontWeight = FontWeight.Bold, color = palette.mark)
        } else {
            Icon(
                painterResource(R.drawable.ic_child_silhouette),
                null,
                Modifier.size(52.dp),
                tint = palette.mark.copy(alpha = 0.75f)
            )
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size(28.dp)
                .background(Navy, CircleShape)
                .border(2.5.dp, Background, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.ic_camera), null, tint = Color.Unspecified)
        }
    }
}

@Composable
private fun SelectField(
    label: String,
    placeholder: String,
    value: String,
    onChange: (String) -> Unit,
    options: List<Pair<String, String>>
) {
    var expanded by remember { mutableStateOf(false) }
    var widthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val shape = RoundedCornerShape(12.dp)
    val selectedLabel = options.firstOrNull { it.first == value }?.second

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Navy, letterSpacing = 0.1.sp)
        Box(Modifier.fillMaxWidth().onSizeChanged { widthPx = it.width }) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(White, shape)
                    .border(1.5.dp, if (expanded) Navy else FieldBorder, shape)
                    .clip(shape)
                    .clickable { expanded = true }
                    .padding(start = 16.dp, end = 40.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    selectedLabel ?: placeholder,
                    fontSize = 15.sp,
                    color = if (selectedLabel != null) Navy else Color(0xFFA0B0C0)
                )
            }
            Icon(
                painterResource(R.drawable.ic_chevron_down),
                null,
                Modifier.align(Alignment.CenterEnd).padding(end = 14.dp),
                tint = Color.Unspecified
            )
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .width(with(density) { widthPx.toDp() })
                    .background(White)
            ) {
                options.forEach { (optionValue, optionLabel) ->
                    DropdownMenuItem(
                        text = { Text(optionLabel, fontSize = 15.sp, color = Navy) },
                        onClick = {
                            onChange(optionValue)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ChildProfileScreen(
    initial: Child?,
    isOnboarding: Boolean,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onSave: (String, String, String, String, Int?) -> Unit,
    onRemove: () -> Unit
) {
    var nickname by rememberSaveable { mutableStateOf(initial?.nickname ?: "") }
    var ageRange by rememberSaveable { mutableStateOf(initial?.ageRange ?: "") }
    var language by rememberSaveable { mutableStateOf(initial?.language ?: "") }
    var platform by rememberSaveable { mutableStateOf(initial?.platform ?: "roblox") }
    var pickedPalette by rememberSaveable { mutableStateOf<Int?>(initial?.paletteIndex) }
    var confirmRemove by remember { mutableStateOf(false) }

    val paletteIndex = pickedPalette
        ?: if (nickname.isNotEmpty()) nickname[0].code % AvatarPalettes.size else 0
    val palette = AvatarPalettes[paletteIndex]
    val canSave = nickname.isNotBlank() && ageRange.isNotEmpty() && language.isNotEmpty() && platform.isNotEmpty()
    val save = { onSave(nickname.trim(), ageRange, language, platform, pickedPalette) }

    SubScreen(
        title = if (initial == null) "Add your child" else "Edit profile",
        subtitle = if (initial == null) "Create a profile to organize safety information."
        else "Update the details for ${initial.nickname}.",
        onBack = onBack,
        bottomBar = {
            if (isOnboarding) {
                BottomActionBar(
                    buttonText = "Save Profile",
                    enabled = canSave,
                    onButtonClick = save,
                    linkText = "Skip for now",
                    onLinkClick = onSkip
                )
            } else {
                SaveBar("Save Profile", save, enabled = canSave)
            }
        }
    ) {
        // Avatar and colour swatches
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ChildAvatar(palette, nickname.trim().take(1))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AvatarPalettes.forEachIndexed { i, p ->
                    Box(
                        Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(p.bg)
                            .border(2.dp, if (i == paletteIndex) p.mark else Color.Transparent, CircleShape)
                            .clickable { pickedPalette = i }
                    )
                }
            }
            Text("Tap icon to change avatar colour", fontSize = 12.sp, color = Slate)
        }

        Spacer(Modifier.height(32.dp))

        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            FormField(
                label = "Child's name or nickname",
                value = nickname,
                onValueChange = { if (it.length <= 50) nickname = it },
                placeholder = "Enter name or nickname"
            )
            SelectField("Age range", "Select age range", ageRange, { ageRange = it }, AgeRangeOptions)
            SelectField("Preferred language", "Select language", language, { language = it }, LanguageOptions)
            SelectField("Platform to monitor", "Select platform", platform, { platform = it }, PlatformOptions)
        }

        Spacer(Modifier.height(20.dp))

        InfoBanner(
            "Use a nickname if you prefer not to store the child's full name.",
            corner = 12.dp,
            verticalPadding = 13.dp
        )

        if (initial != null) {
            Spacer(Modifier.height(24.dp))
            OutlineAction("Remove profile", { confirmRemove = true }, destructive = true)
        }
    }

    if (confirmRemove && initial != null) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            containerColor = White,
            title = { Text("Remove ${initial.nickname}'s profile?", fontWeight = FontWeight.SemiBold, color = Navy) },
            text = {
                Text(
                    "This removes the profile and its alerts from SafeNetix. You can add the profile again later.",
                    color = Slate
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmRemove = false
                    onRemove()
                }) { Text("Remove", color = Red, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = false }) { Text("Cancel", color = Navy) }
            }
        )
    }
}