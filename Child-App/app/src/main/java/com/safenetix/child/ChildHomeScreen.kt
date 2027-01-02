
package com.safenetix.child

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HomeNavy = Color(0xFF142B4A)
private val HomeBackground = Color(0xFFF5F8FC)

@Composable
fun ChildHomeScreen(
    childId: Int,
    deviceId: String,
    onTestCommunication: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = HomeBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Text(
                text = "SafeNetix",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = HomeNavy
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Child Protection",
                fontSize = 16.sp,
                color = HomeNavy
            )

            Spacer(modifier = Modifier.height(36.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "Device Connection",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = HomeNavy
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Child ID: $childId",
                        color = HomeNavy
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Device ID: ${deviceId.take(8)}...",
                        color = HomeNavy
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Pairing credentials saved",
                        color = Color(0xFF23834A),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onTestCommunication,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HomeNavy
                )
            ) {
                Text(
                    text = "Test Communication",
                    fontSize = 16.sp,
                    color = Color.White
                )
            }
        }
    }
}
