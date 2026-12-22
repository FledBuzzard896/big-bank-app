package com.example.bigbank.ui.qr

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.example.bigbank.utils.QrCodeGenerator

@Composable
fun QrCodeDialog(
    payload: String,
    onDismiss: () -> Unit
) {
    val bitmap = remember(payload) { QrCodeGenerator.generate(payload) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("QR для оплаты") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "QR код",
                    modifier = Modifier.size(280.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = payload,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}