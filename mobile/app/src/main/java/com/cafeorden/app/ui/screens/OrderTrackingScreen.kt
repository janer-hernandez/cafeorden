package com.cafeorden.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cafeorden.app.data.model.EstadoPedido
import com.cafeorden.app.ui.theme.*
import com.cafeorden.app.ui.viewmodel.MainViewModel

@Composable
fun OrderTrackingScreen(
    viewModel: MainViewModel,
    onNuevoPedido: () -> Unit
) {
    val pedido by viewModel.pedidoActual.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Seguimiento de Pedido en Tiempo Real",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (pedido == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No hay ningún pedido activo en seguimiento.")
            }
        } else {
            Card(
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Pedido #${pedido!!.id}", style = MaterialTheme.typography.titleLarge)
                    Text("Cliente: ${pedido!!.cliente} | ${pedido!!.mesa}")
                    Spacer(modifier = Modifier.height(12.dp))

                    StatusBadge(estado = pedido!!.estado)

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Secuencia del Estado (RF-04):", fontWeight = FontWeight.Bold)

                    Spacer(modifier = Modifier.height(8.dp))
                    EstadoStepItem("1. PENDIENTE", pedido!!.estado >= EstadoPedido.PENDIENTE)
                    EstadoStepItem("2. EN PREPARACIÓN", pedido!!.estado >= EstadoPedido.EN_PREPARACION)
                    EstadoStepItem("3. LISTO PARA ENTREGA", pedido!!.estado >= EstadoPedido.LISTO)
                    EstadoStepItem("4. ENTREGADO", pedido!!.estado >= EstadoPedido.ENTREGADO)

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Total Pedido: $${String.format("%.0f", pedido!!.total)} COP", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedButton(
                onClick = { viewModel.avanzarEstadoSimulado() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Simular Siguiente Estado (Pruebas)")
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onNuevoPedido,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Volver al Catálogo")
            }
        }
    }
}

@Composable
fun StatusBadge(estado: EstadoPedido) {
    val color = when (estado) {
        EstadoPedido.PENDIENTE -> StatusPending
        EstadoPedido.EN_PREPARACION -> StatusPreparing
        EstadoPedido.LISTO -> StatusReady
        EstadoPedido.ENTREGADO -> StatusDelivered
    }

    Box(
        modifier = Modifier
            .background(color, shape = RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = estado.descripcion.uppercase(),
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun EstadoStepItem(label: String, isActive: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        RadioButton(selected = isActive, onClick = null)
        Text(
            text = label,
            color = if (isActive) MaterialTheme.colorScheme.primary else Color.Gray,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
        )
    }
}
