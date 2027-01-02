
package com.safenetix.child

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val EntryNavy = Color(0xFF142B4A)
private val EntryBackground = Color(0xFFF5F8FC)

@Composable
fun ChildIdEntryScreen(
    isLoading: Boolean,
    message: String,
    onVerifyChild: (Int) -> Unit
) {
    var childIdText by remember {
        mutableStateOf("")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EntryBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Communication Test",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = EntryNavy
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Enter the Child ID to verify this device pairing.",
            fontSize = 15.sp,
            color = Color.DarkGray
        )

        Spacer(modifier = Modifier.height(28.dp))

        OutlinedTextField(
            value = childIdText,
            onValueChange = {
                if (it.all { character -> character.isDigit() }) {
                    childIdText = it
                }
            },
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text("Child ID")
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = EntryNavy,
                unfocusedTextColor = EntryNavy,
                focusedBorderColor = EntryNavy,
                unfocusedBorderColor = EntryNavy,
                focusedLabelColor = EntryNavy,
                unfocusedLabelColor = Color.DarkGray,
                cursorColor = EntryNavy
            ),
            enabled = !isLoading
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                childIdText.toIntOrNull()?.let(onVerifyChild)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            enabled = !isLoading &&
                    childIdText.toIntOrNull()?.let { it > 0 } == true,
            colors = ButtonDefaults.buttonColors(
                containerColor = EntryNavy,
                contentColor = Color.White
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Verify Child")
            }
        }

        if (message.isNotBlank()) {
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = message,
                color = Color(0xFFB3261E),
                fontSize = 14.sp
            )
        }
    }
}
