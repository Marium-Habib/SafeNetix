
package com.safenetix.child

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val StartNavy = Color(0xFF142B4A)
private val StartBlue = Color(0xFF2B5EA7)
private val StartBackground = Color(0xFFF5F8FC)

@Composable
fun ChildStartScreen(
    onPairDevice: () -> Unit,
    onCommunicationTest: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StartBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "SafeNetix",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = StartNavy
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Child Protection",
            fontSize = 16.sp,
            color = Color.DarkGray
        )

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = onPairDevice,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = StartNavy,
                contentColor = Color.White
            )
        ) {
            Text(
                text = "Pair a Device",
                fontSize = 17.sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onCommunicationTest,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = StartBlue,
                contentColor = Color.White
            )
        ) {
            Text(
                text = "Communication Test",
                fontSize = 17.sp
            )
        }
    }
}
