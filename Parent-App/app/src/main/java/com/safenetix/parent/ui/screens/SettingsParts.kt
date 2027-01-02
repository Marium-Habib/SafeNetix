package com.safenetix.parent.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.ui.theme.*

val HairlineColor = Color(0xFFF0F4F8)

@Composable
fun Toggle(on: Boolean, onChange: () -> Unit) {
    val track by animateColorAsState(if (on) Navy else FieldBorder, tween(200), label = "track")
    val thumbX by animateDpAsState(if (on) 22.dp else 3.dp, tween(180), label = "thumb")
    Box(
        Modifier
            .size(width = 46.dp, height = 27.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(track)
            .toggleable(value = on, role = Role.Switch, onValueChange = { onChange() })
    ) {
        Box(
            Modifier
                .offset(x = thumbX, y = 3.dp)
                .size(21.dp)
                .shadow(2.dp, CircleShape)
                .background(White, CircleShape)
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.55.sp,
        color = Slate,
        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
    )
}

@Composable
fun GroupCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .softCard(16.dp)
            .clip(RoundedCornerShape(16.dp)),
        content = content
    )
}