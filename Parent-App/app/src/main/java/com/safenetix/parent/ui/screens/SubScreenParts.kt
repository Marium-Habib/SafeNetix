//Every new screen uses these, which keeps each one short.

package com.safenetix.parent.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R
import com.safenetix.parent.ui.theme.*

/** Standard layout: back button, title, scrolling content, optional bottom bar. */
@Composable
fun SubScreen(
    title: String,
    onBack: () -> Unit,
    subtitle: String? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp)) {
            BackButton(onBack, size = 44.dp, corner = 12.dp)
        }
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 22.dp)) {
            Text(
                title,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 31.sp,
                letterSpacing = (-0.5).sp,
                color = Navy
            )
            if (subtitle != null) {
                Spacer(Modifier.height(7.dp))
                Text(subtitle, fontSize = 14.sp, lineHeight = 22.sp, color = Slate)
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            content()
            Spacer(Modifier.height(28.dp))
        }
        bottomBar?.invoke()
    }
}

@Composable
fun SaveBar(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Column(Modifier.fillMaxWidth().background(Background)) {
        HorizontalDivider(color = IceBlue)
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 12.dp)) {
            PrimaryButton(text, onClick, enabled = enabled)
        }
    }
}

/** White card for form fields. */
@Composable
fun FormCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .softCard(16.dp)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = content
    )
}

data class ToggleItem(
    val title: String,
    val description: String,
    val on: Boolean,
    val onToggle: () -> Unit
)

/** A card with one row per switch. */
@Composable
fun ToggleGroup(items: List<ToggleItem>) {
    GroupCard {
        items.forEachIndexed { i, item ->
            if (i > 0) HorizontalDivider(Modifier.padding(start = 16.dp), color = HairlineColor)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(item.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                    Spacer(Modifier.height(2.dp))
                    Text(item.description, fontSize = 12.5.sp, lineHeight = 18.sp, color = Slate)
                }
                Toggle(item.on, item.onToggle)
            }
        }
    }
}

@Composable
fun WarningBanner(text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFFFFFBF0), RoundedCornerShape(14.dp))
            .border(1.5.dp, Color(0xFFF0D9A8), RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            painterResource(R.drawable.ic_warning_amber),
            null,
            Modifier.padding(top = 1.dp).size(16.dp),
            tint = Color.Unspecified
        )
        Text(text, fontSize = 13.sp, lineHeight = 20.sp, color = Color(0xFF9A6000))
    }
}

@Composable
fun OutlineAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(46.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, if (destructive) Color(0xFFF0B9B2) else FieldBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = White,
            contentColor = if (destructive) Red else Navy
        )
    ) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}