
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

private val VerifiedNavy = Color(0xFF142B4A)
private val VerifiedBackground = Color(0xFFF5F8FC)

@Composable
fun VerifiedChildScreen(
    child: ChildDetailsResponse,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VerifiedBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Child Verified",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = VerifiedNavy
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "This device is authorized for this child.",
            color = Color.DarkGray,
            fontSize = 15.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DetailRow("Child ID", child.child_id.toString())
                DetailRow("Child Name", child.child_name)
                DetailRow("Platform", child.platform)
                DetailRow(
                    "Monitoring",
                    if (child.monitoring_active) "Active" else "Inactive"
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = VerifiedNavy,
                contentColor = Color.White
            )
        ) {
            Text("Continue to Communication Test")
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String
) {
    Column {
        Text(
            text = label,
            color = Color.Gray,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = value,
            color = VerifiedNavy,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
