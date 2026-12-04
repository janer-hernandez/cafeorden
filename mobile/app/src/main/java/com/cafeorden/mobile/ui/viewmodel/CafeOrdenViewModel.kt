package com.cafeorden.mobile.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cafeorden.mobile.data.model.PedidoCreate
import com.cafeorden.mobile.data.model.PedidoItemCreate
import com.cafeorden.mobile.data.model.Producto
import com.cafeorden.mobile.data.remote.ApiClientFactory
import com.cafeorden.mobile.data.repository.ApiResult
import com.cafeorden.mobile.data.repository.CafeOrdenRepository
import com.cafeorden.mobile.data.repository.NetworkCafeOrdenRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class CafeOrdenViewModel(
    private var repository: CafeOrdenRepository = NetworkCafeOrdenRepository(ApiClientFactory.create()),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CafeOrdenUiState())
    val uiState: StateFlow<CafeOrdenUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null

    fun cambiarApiBaseUrl(nuevaUrl: String) {
        val normalized = ApiClientFactory.normalizeBaseUrl(nuevaUrl)
        repository = NetworkCafeOrdenRepository(ApiClientFactory.create(normalized))
        _uiState.update {
            it.copy(
                apiBaseUrl = normalized,
                infoMessage = "Servidor actualizado a $normalized",
            )
        }
        cargarCatalogo()
    }

    fun cargarCatalogo() {
        viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(isLoadingCatalogo = true, errorMessage = null) }
            when (val result = repository.listarProductos()) {
                is ApiResult.Success -> {
                    val productos = result.data
                    val categorias = productos.map { it.categoria }.distinct().sorted()
                    _uiState.update { current ->
                        val carritoLimpio = sincronizarCarritoConCatalogo(current.carrito, productos)
                        val filtrados =
                            aplicarFiltros(
                                productos = productos,
                                categoria = current.categoriaSeleccionada,
                                soloDisponibles = current.soloDisponibles,
                            )
                        current.copy(
                            todosLosProductos = productos,
                            productosFiltrados = filtrados,
                            categorias = categorias,
                            carrito = carritoLimpio,
                            isLoadingCatalogo = false,
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingCatalogo = false,
                            errorMessage = result.message,
                        )
                    }
                }
            }
        }
    }

    fun seleccionarCategoria(categoria: String?) {
        _uiState.update { current ->
            current.copy(
                categoriaSeleccionada = categoria,
                productosFiltrados =
                    aplicarFiltros(
                        productos = current.todosLosProductos,
                        categoria = categoria,
                        soloDisponibles = current.soloDisponibles,
                    ),
            )
        }
    }

    fun toggleSoloDisponibles(soloDisponibles: Boolean) {
        _uiState.update { current ->
            current.copy(
                soloDisponibles = soloDisponibles,
                productosFiltrados =
                    aplicarFiltros(
                        productos = current.todosLosProductos,
                        categoria = current.categoriaSeleccionada,
                        soloDisponibles = soloDisponibles,
                    ),
            )
        }
    }

    fun agregarAlCarrito(producto: Producto) {
        if (!producto.disponible) {
            _uiState.update {
                it.copy(errorMessage = "El producto '${producto.nombre}' está agotado.")
            }
            return
        }
        _uiState.update { current ->
            val updated = current.carrito.toMutableMap()
            val existente = updated[producto.id]
            val nuevaCantidad = (existente?.cantidad ?: 0) + 1
            updated[producto.id] = CartEntry(producto = producto, cantidad = nuevaCantidad)
            current.copy(carrito = updated, errorMessage = null)
        }
    }

    fun actualizarCantidad(
        productoId: Int,
        delta: Int,
    ) {
        _uiState.update { current ->
            val updated = current.carrito.toMutableMap()
            val entry = updated[productoId] ?: return@update current
            val nuevaCantidad = entry.cantidad + delta
            if (nuevaCantidad <= 0) {
                updated.remove(productoId)
            } else {
                updated[productoId] = entry.copy(cantidad = nuevaCantidad)
            }
            current.copy(carrito = updated)
        }
    }

    fun actualizarClienteNombre(nombre: String) {
        _uiState.update { it.copy(clienteNombre = nombre) }
    }

    fun actualizarNotasPedido(notas: String) {
        _uiState.update { it.copy(notasPedido = notas) }
    }

    fun confirmarPedido() {
        val current = _uiState.value
        if (current.isSubmittingOrder) {
            return
        }
        if (current.carrito.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Agrega al menos un producto al carrito.") }
            return
        }
        val nombreLimpio = current.clienteNombre.trim()
        if (nombreLimpio.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Ingresa el nombre del cliente.") }
            return
        }

        val payload =
            PedidoCreate(
                clienteNombre = nombreLimpio,
                notas = current.notasPedido.trim().takeIf { it.isNotEmpty() },
                items =
                    current.carrito.values.map { entry ->
                        PedidoItemCreate(productoId = entry.producto.id, cantidad = entry.cantidad)
                    },
            )

        viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(isSubmittingOrder = true, errorMessage = null) }
            when (val result = repository.crearPedido(payload)) {
                is ApiResult.Success -> {
                    val pedido = result.data
                    _uiState.update {
                        it.copy(
                            isSubmittingOrder = false,
                            carrito = emptyMap(),
                            notasPedido = "",
                            ultimoPedidoCreado = pedido,
                            codigoSeguimiento = pedido.codigo,
                            pedidoEnSeguimiento = pedido,
                            infoMessage = "Pedido ${pedido.codigo} confirmado exitosamente.",
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmittingOrder = false,
                            errorMessage = result.message,
                        )
                    }
                }
            }
        }
    }

    fun actualizarCodigoSeguimiento(codigo: String) {
        _uiState.update { it.copy(codigoSeguimiento = codigo) }
    }

    fun consultarPedidoSeguimiento(silencioso: Boolean = false) {
        val codigo = _uiState.value.codigoSeguimiento.trim()
        if (codigo.isEmpty()) {
            if (!silencioso) {
                _uiState.update {
                    it.copy(errorMessage = "Ingresa un código o ID de pedido (ej. ORD-0001).")
                }
            }
            return
        }

        viewModelScope.launch(ioDispatcher) {
            if (!silencioso) {
                _uiState.update { it.copy(isTrackingLoading = true, errorMessage = null) }
            }
            when (val result = repository.buscarPedido(codigo)) {
                is ApiResult.Success -> {
                    val encontrado = result.data
                    _uiState.update {
                        it.copy(
                            isTrackingLoading = false,
                            pedidoEnSeguimiento = encontrado,
                            errorMessage =
                                if (encontrado == null && !silencioso) {
                                    "No se encontró un pedido con código/ID '$codigo'."
                                } else {
                                    it.errorMessage
                                },
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isTrackingLoading = false,
                            errorMessage = if (silencioso) it.errorMessage else result.message,
                        )
                    }
                }
            }
        }
    }

    fun iniciarPollingSeguimiento(intervaloMs: Long = POLLING_INTERVAL_MS) {
        detenerPollingSeguimiento()
        pollingJob =
            viewModelScope.launch(ioDispatcher) {
                while (isActive) {
                    delay(intervaloMs)
                    if (_uiState.value.codigoSeguimiento.isNotBlank()) {
                        consultarPedidoSeguimiento(silencioso = true)
                    }
                }
            }
    }

    fun detenerPollingSeguimiento() {
        pollingJob?.cancel()
        pollingJob = null
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    override fun onCleared() {
        detenerPollingSeguimiento()
        super.onCleared()
    }

    private fun aplicarFiltros(
        productos: List<Producto>,
        categoria: String?,
        soloDisponibles: Boolean,
    ): List<Producto> =
        productos.filter { producto ->
            val matchCategoria =
                categoria.isNullOrBlank() ||
                    producto.categoria.equals(categoria, ignoreCase = true)
            val matchDisponible = !soloDisponibles || producto.disponible
            matchCategoria && matchDisponible
        }

    private fun sincronizarCarritoConCatalogo(
        carritoActual: Map<Int, CartEntry>,
        productos: List<Producto>,
    ): Map<Int, CartEntry> {
        val porId = productos.associateBy { it.id }
        return carritoActual
            .mapNotNull { (id, entry) ->
                val vigente = porId[id]
                if (vigente != null && vigente.disponible) {
                    id to entry.copy(producto = vigente)
                } else {
                    null
                }
            }.toMap()
    }

    companion object {
        const val POLLING_INTERVAL_MS = 6000L
    }
}
