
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF142B4A)
private val Blue = Color(0xFF2B5EA7)
private val Background = Color(0xFFF5F8FC)

@Composable
fun PairingScreen(
    onPair: (Int, String) -> Unit,
    isLoading: Boolean,
    message: String,
    isSuccess: Boolean
) {
    var childId by remember { mutableStateOf("") }
    var pairingCode by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Background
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
                color = Navy,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Connect Your Device",
                color = Navy,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Enter the child ID and 8-digit pairing code provided through the Parent app.",
                color = Color(0xFF263445),
                textAlign = TextAlign.Center,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(32.dp))

            OutlinedTextField(
                value = childId,
                onValueChange = {
                    if (it.all(Char::isDigit) && it.length <= 10) {
                        childId = it
                    }
                },
                label = { Text("Child ID") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Navy,
                    unfocusedTextColor = Navy,
                    focusedLabelColor = Blue,
                    unfocusedLabelColor = Color(0xFF526477),
                    cursorColor = Blue,
                    focusedBorderColor = Blue,
                    focusedPlaceholderColor = Navy,
                    unfocusedPlaceholderColor = Navy,
                    unfocusedBorderColor = Color(0xFF8293A8)
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = pairingCode,
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = Color(0xFF142B4A),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                ),
                onValueChange = {
                    if (it.all(Char::isDigit) && it.length <= 8) {
                        pairingCode = it
                    }
                },
                label = {
                    Text(
                        "8-digit Pairing Code",
                        color = Navy,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val id = childId.toIntOrNull()
                    if (id != null && id > 0 && pairingCode.length == 8) {
                        onPair(id, pairingCode)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                enabled = !isLoading &&
                        childId.toIntOrNull() != null &&
                        (childId.toIntOrNull() ?: 0) > 0 &&
                        pairingCode.length == 8,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF142B4A),
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFF8293A8),
                    disabledContentColor = Color.White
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
                        "Link Device",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            if (message.isNotBlank()) {
                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = message,
                    color = if (isSuccess) Color(0xFF218653)
                    else Color(0xFFC0392B),
                    textAlign = TextAlign.Center,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Your device will be securely connected to your parent's SafeNetix account.",
                color = Color(0xFF263445),
                textAlign = TextAlign.Center,
                fontSize = 12.sp
            )
        }
    }
}
