//This has Language and Alert display.

package com.safenetix.parent.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.ui.theme.*

@Composable
private fun ChoiceChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .height(44.dp)
            .clip(shape)
            .background(if (selected) Navy else White)
            .border(1.5.dp, if (selected) Navy else FieldBorder, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) White else Slate
        )
    }
}

@Composable
fun AlertDisplayScreen(onBack: () -> Unit) {
    var compact by rememberSaveable { mutableStateOf(false) }
    var showRisk by rememberSaveable { mutableStateOf(true) }
    var showLanguage by rememberSaveable { mutableStateOf(true) }
    var showSource by rememberSaveable { mutableStateOf(true) }
    var showWhy by rememberSaveable { mutableStateOf(true) }

    SubScreen(
        title = "Alert display",
        subtitle = "Choose how alerts are shown to you.",
        onBack = onBack
    ) {
        SectionTitle("Layout")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChoiceChip("Detailed", !compact, Modifier.weight(1f)) { compact = false }
            ChoiceChip("Compact", compact, Modifier.weight(1f)) { compact = true }
        }

        Spacer(Modifier.height(24.dp))

        SectionTitle("What alerts show")
        ToggleGroup(
            listOf(
                ToggleItem("Risk level", "A Low, Medium, or High label on each alert.", showRisk) { showRisk = !showRisk },
                ToggleItem("Detected language", "English, Roman Urdu, or mixed.", showLanguage) { showLanguage = !showLanguage },
                ToggleItem("Source", "Whether an alert came from text, voice, or video.", showSource) { showSource = !showSource },
                ToggleItem("Short explanation", "A one-line “why this was flagged” on the alert card.", showWhy) { showWhy = !showWhy }
            )
        )
    }
}