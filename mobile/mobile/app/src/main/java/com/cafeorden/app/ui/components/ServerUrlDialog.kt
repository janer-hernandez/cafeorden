package com.cafeorden.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cafeorden.app.data.remote.RetrofitClient

@Composable
fun ServerUrlDialog(
    onDismiss: () -> Unit
) {
    var urlText by remember { mutableStateOf(RetrofitClient.baseUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configurar Servidor Backend") },
        text = {
            Column {
                Text(
                    text = "Ingresa la dirección base del backend REST (ej: http://10.0.2.2:8000 o la IP de tu PC):",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    label = { Text("URL Base") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    RetrofitClient.updateBaseUrl(urlText)
                    onDismiss()
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
