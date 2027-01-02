
package com.safenetix.child

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val TestNavy = Color(0xFF142B4A)
private val TestBlue = Color(0xFF2B5EA7)
private val TestBackground = Color(0xFFF5F8FC)

@Composable
fun CommunicationTestScreen(
    isLoading: Boolean,
    message: String,
    isSuccess: Boolean,
    onSendMessage: (String, String) -> Unit
) {
    var sender by remember { mutableStateOf("Stranger") }
    var messageContent by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TestBackground)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Communication Test",
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = TestNavy
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Evaluation / Demo Mode",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TestBlue
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Enter a sample conversation message to test SafeNetix AI analysis.",
            fontSize = 15.sp,
            color = Color.DarkGray
        )

        Spacer(modifier = Modifier.height(28.dp))

        OutlinedTextField(
            value = sender,
            onValueChange = { sender = it },
            label = { Text("Sender (e.g. Child or Stranger)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !isLoading,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TestNavy,
                unfocusedTextColor = TestNavy,
                focusedBorderColor = TestNavy,
                unfocusedBorderColor = TestBlue,
                focusedLabelColor = TestNavy,
                unfocusedLabelColor = Color.DarkGray,
                cursorColor = TestNavy
            )
        )

        Spacer(modifier = Modifier.height(18.dp))

        OutlinedTextField(
            value = messageContent,
            onValueChange = { messageContent = it },
            label = { Text("Conversation Message") },
            placeholder = { Text("Type your sample message here...") },
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            enabled = !isLoading,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TestNavy,
                unfocusedTextColor = TestNavy,
                focusedBorderColor = TestNavy,
                unfocusedBorderColor = TestBlue,
                focusedLabelColor = TestNavy,
                unfocusedLabelColor = Color.DarkGray,
                focusedPlaceholderColor = Color.DarkGray,
                unfocusedPlaceholderColor = Color.DarkGray,
                cursorColor = TestNavy
            )
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                if (sender.isNotBlank() && messageContent.isNotBlank()) {
                    onSendMessage(sender.trim(), messageContent.trim())
                }
            },
            enabled = !isLoading &&
                    sender.isNotBlank() &&
                    messageContent.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TestNavy,
                contentColor = Color.White
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = "Send for AI Analysis",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (message.isNotBlank()) {
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = message,
                color = if (isSuccess) Color(0xFF167A42)
                else Color(0xFFB3261E),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
