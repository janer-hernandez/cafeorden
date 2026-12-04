package com.cafeorden.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cafeorden.mobile.data.model.EstadoPedido
import com.cafeorden.mobile.data.model.Producto
import com.cafeorden.mobile.ui.viewmodel.CafeOrdenUiState
import com.cafeorden.mobile.ui.viewmodel.CafeOrdenViewModel
import java.text.NumberFormat
import java.util.Locale

private val CurrencyFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale("es", "CO"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CafeOrdenApp(viewModel: CafeOrdenViewModel) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showServerDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.cargarCatalogo()
    }

    DisposableEffect(Unit) {
        viewModel.iniciarPollingSeguimiento()
        onDispose { viewModel.detenerPollingSeguimiento() }
    }

    LaunchedEffect(state.errorMessage, state.infoMessage) {
        val message = state.errorMessage ?: state.infoMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.limpiarMensajes()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("CaféOrden", fontWeight = FontWeight.Bold) },
                actions = {
                    TextButton(onClick = { showServerDialog = true }) {
                        Text("Servidor")
                    }
                    TextButton(onClick = { viewModel.cargarCatalogo() }) {
                        Text("↻")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Text("☕") },
                    label = { Text("Catálogo") },
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Text("🛒") },
                    label = { Text("Pedido (${state.cantidadTotalItems})") },
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Text("🔎") },
                    label = { Text("Seguimiento") },
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
        ) {
            when (selectedTab) {
                0 ->
                    CatalogoScreen(
                        state = state,
                        onSelectCategoria = viewModel::seleccionarCategoria,
                        onAgregar = viewModel::agregarAlCarrito,
                        onIrACarrito = { selectedTab = 1 },
                    )
                1 ->
                    CarritoScreen(
                        state = state,
                        onChangeCantidad = viewModel::actualizarCantidad,
                        onChangeCliente = viewModel::actualizarClienteNombre,
                        onChangeNotas = viewModel::actualizarNotasPedido,
                        onConfirmar = viewModel::confirmarPedido,
                        onVerSeguimiento = { selectedTab = 2 },
                    )
                2 ->
                    SeguimientoScreen(
                        state = state,
                        onChangeCodigo = viewModel::actualizarCodigoSeguimiento,
                        onConsultar = { viewModel.consultarPedidoSeguimiento(silencioso = false) },
                    )
            }
        }
    }

    if (showServerDialog) {
        ServerConfigDialog(
            currentUrl = state.apiBaseUrl,
            onDismiss = { showServerDialog = false },
            onSave = { nuevaUrl ->
                viewModel.cambiarApiBaseUrl(nuevaUrl)
                showServerDialog = false
            },
        )
    }
}

@Composable
private fun CatalogoScreen(
    state: CafeOrdenUiState,
    onSelectCategoria: (String?) -> Unit,
    onAgregar: (Producto) -> Unit,
    onIrACarrito: () -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            FilterChip(
                selected = state.categoriaSeleccionada == null,
                onClick = { onSelectCategoria(null) },
                label = { Text("Todas") },
            )
        }
        items(state.categorias) { categoria ->
            FilterChip(
                selected = state.categoriaSeleccionada == categoria,
                onClick = { onSelectCategoria(categoria) },
                label = { Text(categoria) },
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    if (state.cantidadTotalItems > 0) {
        Button(
            onClick = onIrACarrito,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                "Confirmar Pedido (${state.cantidadTotalItems}) · " +
                    CurrencyFormat.format(state.totalCarrito),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(state.productosFiltrados, key = { it.id }) { producto ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors =
                    CardDefaults.cardColors(
                        containerColor =
                            if (producto.disponible) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                Color(0xFFEEEEEE)
                            },
                    ),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(producto.categoria, style = MaterialTheme.typography.labelSmall)
                        AssistChip(
                            onClick = {},
                            enabled = false,
                            label = {
                                Text(if (producto.disponible) "Disponible" else "Agotado")
                            },
                        )
                    }
                    Text(
                        producto.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (producto.descripcion.isNotBlank()) {
                        Text(producto.descripcion, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            CurrencyFormat.format(producto.precioUnitario),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Button(
                            onClick = { onAgregar(producto) },
                            enabled = producto.disponible,
                        ) {
                            Text(if (producto.disponible) "+ Agregar" else "Agotado")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CarritoScreen(
    state: CafeOrdenUiState,
    onChangeCantidad: (Int, Int) -> Unit,
    onChangeCliente: (String) -> Unit,
    onChangeNotas: (String) -> Unit,
    onConfirmar: () -> Unit,
    onVerSeguimiento: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        state.ultimoPedidoCreado?.let { pedido ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "✓ Pedido confirmado: ${pedido.codigo}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text("Total: ${CurrencyFormat.format(pedido.total)} · Estado: ${pedido.estado.etiqueta}")
                    TextButton(onClick = onVerSeguimiento) {
                        Text("Ver seguimiento en tiempo real →")
                    }
                }
            }
        }

        OutlinedTextField(
            value = state.clienteNombre,
            onValueChange = onChangeCliente,
            label = { Text("Nombre del cliente") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        OutlinedTextField(
            value = state.notasPedido,
            onValueChange = onChangeNotas,
            label = { Text("Notas (opcional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        LazyColumn(
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.carrito.values.toList(), key = { it.producto.id }) { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.producto.nombre, fontWeight = FontWeight.SemiBold)
                        Text(CurrencyFormat.format(entry.subtotal))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { onChangeCantidad(entry.producto.id, -1) }) {
                            Text("-")
                        }
                        Text(
                            text = " ${entry.cantidad} ",
                            fontWeight = FontWeight.Bold,
                        )
                        OutlinedButton(onClick = { onChangeCantidad(entry.producto.id, 1) }) {
                            Text("+")
                        }
                    }
                }
            }
        }

        Text(
            "Total: ${CurrencyFormat.format(state.totalCarrito)}",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )

        Button(
            onClick = onConfirmar,
            enabled = state.carrito.isNotEmpty() && !state.isSubmittingOrder,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (state.isSubmittingOrder) "Enviando..." else "Confirmar Pedido")
        }
    }
}

@Composable
private fun SeguimientoScreen(
    state: CafeOrdenUiState,
    onChangeCodigo: (String) -> Unit,
    onConsultar: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = state.codigoSeguimiento,
                onValueChange = onChangeCodigo,
                label = { Text("Código o ID (ej. ORD-0001)") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            Button(
                onClick = onConsultar,
                enabled = !state.isTrackingLoading,
            ) {
                Text("Consultar")
            }
        }

        Text(
            "Actualización automática (polling) cada 6 segundos.",
            style = MaterialTheme.typography.bodySmall,
        )

        state.pedidoEnSeguimiento?.let { pedido ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "${pedido.codigo} — ${pedido.clienteNombre}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Estado actual: ${pedido.estado.etiqueta} (${pedido.estado.paso}/4)",
                        fontWeight = FontWeight.SemiBold,
                    )
                    EstadoPedido.entries.forEach { paso ->
                        val prefix =
                            when {
                                paso.paso < pedido.estado.paso -> "✓"
                                paso == pedido.estado -> "▶"
                                else -> "○"
                            }
                        Text("$prefix ${paso.paso}. ${paso.etiqueta}")
                    }
                    Text(
                        "Total: ${CurrencyFormat.format(pedido.total)}",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun ServerConfigDialog(
    currentUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var inputUrl by remember { mutableStateOf(currentUrl) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("URL Base de la API") },
        text = {
            OutlinedTextField(
                value = inputUrl,
                onValueChange = { inputUrl = it },
                label = { Text("Ej. http://10.0.2.2:8000/") },
                singleLine = true,
            )
        },
        confirmButton = {
            Button(onClick = { onSave(inputUrl) }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}
