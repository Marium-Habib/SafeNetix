package com.safenetix.parent.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*

/** White rounded card with a soft shadow and light border. */
fun Modifier.softCard(radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .shadow(2.dp, shape)
        .background(White, shape)
        .border(1.dp, IceBlue, shape)
}

/** Small rounded label, like "Review" or "Low concern". */
@Composable
fun Pill(
    text: String,
    background: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 11.sp,
    hPad: Dp = 9.dp,
    vPad: Dp = 3.dp,
    borderColor: Color? = null,
    fontWeight: FontWeight = FontWeight.SemiBold
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .background(background, shape)
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .padding(horizontal = hPad, vertical = vPad)
    ) {
        Text(text, fontSize = fontSize, fontWeight = fontWeight, color = textColor, maxLines = 1)
    }
}

enum class NavTab { Home, Alerts, Child, Settings }

@Composable
private fun RowScope.NavItem(icon: Int, label: String, active: Boolean, onClick: () -> Unit) {
    val color = if (active) Navy else Grey
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
    ) {
        Icon(painterResource(icon), null, Modifier.size(22.dp), tint = color)
        Text(
            label,
            fontSize = 10.5.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = color
        )
    }
}

@Composable
fun BottomNav(active: NavTab, onChange: (NavTab) -> Unit) {
    Column(Modifier.fillMaxWidth().background(White)) {
        HorizontalDivider(color = IceBlue)
        Row(
            Modifier
                .navigationBarsPadding()
                .height(72.dp)
                .padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(R.drawable.ic_nav_home, "Home", active == NavTab.Home) { onChange(NavTab.Home) }
            NavItem(R.drawable.ic_nav_alerts, "Alerts", active == NavTab.Alerts) { onChange(NavTab.Alerts) }
            NavItem(R.drawable.ic_nav_child, "Child", active == NavTab.Child) { onChange(NavTab.Child) }
            NavItem(R.drawable.ic_nav_settings, "Settings", active == NavTab.Settings) { onChange(NavTab.Settings) }
        }
    }
}