package com.safenetix.parent.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*

@Composable
fun BackButton(onClick: () -> Unit, size: Dp = 36.dp, corner: Dp = 10.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(IceBlue)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(R.drawable.ic_back), "Back", tint = Color.Unspecified)
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .scale(if (pressed && enabled) 0.985f else 1f),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (pressed) DeepNavy else Navy,
            contentColor = White,
            disabledContainerColor = Color(0xFFA8BAC9),
            disabledContentColor = White
        )
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun BottomActionBar(
    buttonText: String,
    enabled: Boolean,
    onButtonClick: () -> Unit,
    linkText: String,
    onLinkClick: () -> Unit
) {
    Column(Modifier.fillMaxWidth().background(Background)) {
        HorizontalDivider(color = IceBlue)
        Column(
            Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PrimaryButton(buttonText, onButtonClick, enabled = enabled)
            Spacer(Modifier.height(14.dp))
            Text(
                linkText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Slate,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .clickable(onClick = onLinkClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun InfoBanner(text: String, corner: Dp = 16.dp, verticalPadding: Dp = 15.dp) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(IceBlue, RoundedCornerShape(corner))
            .padding(horizontal = 16.dp, vertical = verticalPadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(painterResource(R.drawable.ic_info), null, Modifier.padding(top = 2.dp), tint = Color.Unspecified)
        Text(text, fontSize = 13.sp, lineHeight = 20.sp, color = Blue)
    }
}

@Composable
fun ConsentCheckbox(checked: Boolean, onChange: () -> Unit, text: String) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onChange),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(20.dp)
                .background(if (checked) Navy else White, RoundedCornerShape(6.dp))
                .border(2.dp, if (checked) Navy else FieldBorder, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(Icons.Filled.Check, null, Modifier.size(13.dp), tint = White)
            }
        }
        Text(text, fontSize = 13.5.sp, lineHeight = 22.sp, color = Navy)
    }
}