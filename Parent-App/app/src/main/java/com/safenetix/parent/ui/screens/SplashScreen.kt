package com.safenetix.parent.ui.screens

import androidx.compose.ui.layout.ContentScale //added

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenetix.parent.R

@Composable
fun SplashScreen(exiting: Boolean) {
    val fade by animateFloatAsState(if (exiting) 0f else 1f, tween(300), label = "splashFade")

    Box(
        Modifier
            .fillMaxSize()
            .alpha(fade)
            .background(Color(0xFF152D4D))
    ) {
        Column(
            Modifier.align(BiasAlignment(0f, -0.22f)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.safenetix_logo),
               contentDescription = "SafeNetix",
                //added to enlarge logo
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.size(100.dp)
            )
            Spacer(Modifier.height(26.dp))
            Text(
                "SafeNetix",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                color = Color.White
            )
        }
        Text(
            "Intelligent • Multilingual • Privacy-aware",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 34.dp),
            fontSize = 12.sp,
            letterSpacing = 0.15.sp,
            color = Color(0xFFC0CDDF),
            textAlign = TextAlign.Center
        )
    }
}