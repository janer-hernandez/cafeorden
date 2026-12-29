package com.cafeorden.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cafeorden.app.data.model.ItemCarrito
import com.cafeorden.app.ui.viewmodel.MainViewModel

@Composable
fun CartScreen(
    viewModel: MainViewModel,
    onPedidoConfirmado: () -> Unit
) {
    val carrito by viewModel.carrito.collectAsState()
    val total = carrito.sumOf { it.subtotal }

    var clienteNombre by remember { mutableStateOf("") }
    var mesaNumero by remember { mutableStateOf("Mesa 1") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Carrito de Compras",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (carrito.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("El carrito está vacío. Agrega productos desde el catálogo.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(carrito) { item ->
                    CartItemRow(
                        item = item,
                        onEliminar = { viewModel.eliminarDelCarrito(item.producto.id) }
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            OutlinedTextField(
                value = clienteNombre,
                onValueChange = { clienteNombre = it },
                label = { Text("Nombre del Cliente") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = mesaNumero,
                onValueChange = { mesaNumero = it },
                label = { Text("Número o Identificador de Mesa") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total:",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "$${String.format("%.0f", total)} COP",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    if (clienteNombre.isNotBlank()) {
                        viewModel.realizarPedido(clienteNombre, mesaNumero, onPedidoConfirmado)
                    }
                },
                enabled = clienteNombre.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Confirmar y Realizar Pedido")
            }
        }
    }
}

@Composable
fun CartItemRow(item: ItemCarrito, onEliminar: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.producto.nombre, fontWeight = FontWeight.Bold)
            Text("Cantidad: ${item.cantidad} x $${String.format("%.0f", item.producto.precio)}")
        }
        Text(
            text = "$${String.format("%.0f", item.subtotal)}",
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        IconButton(onClick = onEliminar) {
            Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
        }
    }
}
