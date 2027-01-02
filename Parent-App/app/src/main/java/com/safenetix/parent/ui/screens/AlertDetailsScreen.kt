package com.safenetix.parent.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*
import kotlinx.coroutines.delay

private val SoftLine = Color(0xFFF0F4F8)

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.55.sp,
        color = Slate
    )
}

@Composable
private fun SectionCard(padding: PaddingValues, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(White, RoundedCornerShape(16.dp))
            .border(1.dp, IceBlue, RoundedCornerShape(16.dp))
            .padding(padding),
        content = content
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, color = Slate)
        Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = Navy)
    }
}

@Composable
private fun StepRow(n: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.padding(top = 1.dp).size(24.dp).background(IceBlue, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("$n", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Navy)
        }
        Text(text, fontSize = 14.sp, lineHeight = 22.sp, color = Navy, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
fun AlertDetailsScreen(
    alert: AlertItem,
    alreadyReviewed: Boolean,
    savedForLater: Boolean,
    onBack: () -> Unit,
    onMarkReviewed: () -> Unit,
    onKeepForLater: () -> Unit,
    onToggleSaved: () -> Unit
) {
    val openedAsReviewed = remember { alreadyReviewed }
    var marked by rememberSaveable { mutableStateOf(alreadyReviewed) }
    val saved = savedForLater

    // After you tap "Mark as reviewed", show the green button briefly, then go back
    LaunchedEffect(marked) {
        if (marked && !openedAsReviewed) {
            delay(800)
            onBack()
        }
    }

    val primaryInteraction = remember { MutableInteractionSource() }
    val primaryPressed by primaryInteraction.collectIsPressedAsState()
    val secondaryInteraction = remember { MutableInteractionSource() }
    val secondaryPressed by secondaryInteraction.collectIsPressedAsState()

    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top row
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackButton(onBack)
            Text("Alert details", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp, color = Navy)
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (saved) Modifier.background(IceBlue)
                        else Modifier.border(1.dp, IceBlue, RoundedCornerShape(10.dp))
                    )
                    .clickable(onClick = onToggleSaved),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(if (saved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark),
                    "Save alert",
                    tint = Color.Unspecified
                )
            }
        }

        // Scroll area
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 16.dp)
        ) {
            // Status card
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(White, RoundedCornerShape(20.dp))
                    .border(
                        1.5.dp,
                        when (alert.level) {
                            RiskLevel.Severe -> Color(0xFF8E244D)
                            RiskLevel.High -> Color(0xFFF2C4BE)
                            RiskLevel.Medium -> Color(0xFFF0D9A8)
                            RiskLevel.Low -> Color(0xFFD5EBDD)
                        },
                        RoundedCornerShape(20.dp)
                    )
                    .padding(20.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).background(alert.level.bg, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(R.drawable.ic_warning_amber), null, tint = Color.Unspecified)
                    }
                    Pill(
                        alert.level.label,
                        background = alert.level.bg,
                        textColor = alert.level.text,
                        fontSize = 12.sp,
                        hPad = 10.dp,
                        vPad = 4.dp
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    alert.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 22.sp,
                    letterSpacing = (-0.3).sp,
                    color = Navy
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "This alert points to a pattern that may deserve a parent's attention. It is not a final judgment.",
                    fontSize = 13.5.sp,
                    lineHeight = 22.sp,
                    color = Slate
                )
            }

            Spacer(Modifier.height(24.dp))

            // Where it came from
            SectionLabel("Where this came from")
            Spacer(Modifier.height(14.dp))
            SectionCard(PaddingValues(0.dp)) {
                DetailRow("Source app", alert.sourceApp)
                HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = SoftLine)
                DetailRow("Type", alert.modality)
                HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = SoftLine)
                DetailRow("Language", alert.language)
                HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = SoftLine)
                DetailRow("When", alert.time)
            }

            Spacer(Modifier.height(24.dp))

            SectionLabel("Risk Score")
            Spacer(Modifier.height(14.dp))
            SectionCard(PaddingValues(18.dp)) {
                Text(
                    "${alert.riskScore}/100",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
            }
            Spacer(Modifier.height(24.dp))

            // Why this was flagged
            SectionLabel("Why this was flagged")
            Spacer(Modifier.height(14.dp))
            SectionCard(PaddingValues(18.dp)) {
                Text(alert.summary, fontSize = 14.sp, lineHeight = 22.sp, color = Navy)
            }

            Spacer(Modifier.height(24.dp))

            // Supporting context
            SectionLabel("Supporting context")
            Spacer(Modifier.height(14.dp))
            SectionCard(PaddingValues(18.dp)) {
                alert.context.forEachIndexed { i, line ->
                    if (i > 0) Spacer(Modifier.height(14.dp))
                    Text(
                        line.sender.uppercase(),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        color = if (line.sender.startsWith("Your")) Blue else Slate
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(line.text, fontSize = 14.sp, lineHeight = 21.sp, color = Navy)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Sample messages shown for demonstration.", fontSize = 11.5.sp, color = Grey)

            Spacer(Modifier.height(24.dp))

            // Next steps
            SectionLabel("Recommended next steps")
            Spacer(Modifier.height(14.dp))
            SectionCard(PaddingValues(18.dp)) {
                StepRow(1, "Review the surrounding conversation.")
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(Modifier.padding(start = 36.dp), color = SoftLine)
                Spacer(Modifier.height(14.dp))
                StepRow(2, "Talk calmly with your child.")
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(Modifier.padding(start = 36.dp), color = SoftLine)
                Spacer(Modifier.height(14.dp))
                StepRow(3, "Check whether the behavior is repeated.")
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(Modifier.padding(start = 36.dp), color = SoftLine)
                Spacer(Modifier.height(14.dp))
                StepRow(4, "Use the available privacy or safety controls if needed.")
            }

            Spacer(Modifier.height(24.dp))

            // Disclaimer
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(SoftLine, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(painterResource(R.drawable.ic_info_slate), null, Modifier.padding(top = 1.dp), tint = Color.Unspecified)
                Text(
                    "SafeNetix provides supportive information. Use your judgment and seek appropriate help when necessary.",
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                    color = Slate
                )
            }

            Spacer(Modifier.height(28.dp))
        }

        // Bottom actions
        Column(Modifier.fillMaxWidth().background(Background)) {
            HorizontalDivider(color = IceBlue)
            Column(
                Modifier.padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        marked = true
                        onMarkReviewed()
                    },
                    interactionSource = primaryInteraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .scale(if (primaryPressed) 0.985f else 1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            marked -> Green
                            primaryPressed -> DeepNavy
                            else -> Navy
                        },
                        contentColor = White
                    )
                ) {
                    if (marked) {
                        Icon(Icons.Filled.Check, null, Modifier.size(16.dp), tint = White)
                        Spacer(Modifier.width(8.dp))
                        Text("Marked as reviewed", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    } else {
                        Text("Mark as reviewed", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                OutlinedButton(
                    onClick = onToggleSaved,
                    interactionSource = secondaryInteraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .scale(if (secondaryPressed) 0.985f else 1f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, FieldBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (secondaryPressed) Color(0xFFE0EAF4) else White,
                        contentColor = Navy
                    )
                ) {
                    Text(
                        text = if (savedForLater) "Remove from Saved" else "Keep for later",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}