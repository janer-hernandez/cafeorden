package com.cafeorden.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cafeorden.app.data.model.*
import com.cafeorden.app.repository.CafeOrdenRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: CafeOrdenRepository = CafeOrdenRepository()
) : ViewModel() {

    private val _productos = MutableStateFlow<List<Producto>>(emptyList())
    val productos: StateFlow<List<Producto>> = _productos.asStateFlow()

    private val _categoriaSeleccionada = MutableStateFlow("Todos")
    val categoriaSeleccionada: StateFlow<String> = _categoriaSeleccionada.asStateFlow()

    private val _cargandoCatalogo = MutableStateFlow(false)
    val cargandoCatalogo: StateFlow<Boolean> = _cargandoCatalogo.asStateFlow()

    private val _carrito = MutableStateFlow<List<ItemCarrito>>(emptyList())
    val carrito: StateFlow<List<ItemCarrito>> = _carrito.asStateFlow()

    private val _pedidoActivo = MutableStateFlow<Pedido?>(null)
    val pedidoActivo: StateFlow<Pedido?> = _pedidoActivo.asStateFlow()

    private val _mensajeNotificacion = MutableStateFlow<String?>(null)
    val mensajeNotificacion: StateFlow<String?> = _mensajeNotificacion.asStateFlow()

    private var pollingJob: Job? = null

    init {
        cargarProductos()
    }

    fun cargarProductos() {
        viewModelScope.launch {
            _cargandoCatalogo.value = true
            val result = repository.fetchProductos()
            result.onSuccess {
                _productos.value = it
            }.onFailure {
                _mensajeNotificacion.value = "Error al cargar catálogo: ${it.message}"
            }
            _cargandoCatalogo.value = false
        }
    }

    fun seleccionarCategoria(categoria: String) {
        _categoriaSeleccionada.value = categoria
    }

    fun agregarAlCarrito(producto: Producto) {
        val listaActual = _carrito.value.toMutableList()
        val index = listaActual.indexOfFirst { it.producto.id == producto.id }
        if (index >= 0) {
            val item = listaActual[index]
            listaActual[index] = item.copy(cantidad = item.cantidad + 1)
        } else {
            listaActual.add(ItemCarrito(producto, 1))
        }
        _carrito.value = listaActual
        _mensajeNotificacion.value = "${producto.nombre} agregado al carrito"
    }

    fun modificarCantidadCarrito(productoId: String, delta: Int) {
        val listaActual = _carrito.value.toMutableList()
        val index = listaActual.indexOfFirst { it.producto.id == productoId }
        if (index >= 0) {
            val nuevaCantidad = listaActual[index].cantidad + delta
            if (nuevaCantidad <= 0) {
                listaActual.removeAt(index)
            } else {
                listaActual[index] = listaActual[index].copy(cantidad = nuevaCantidad)
            }
            _carrito.value = listaActual
        }
    }

    fun vaciarCarrito() {
        _carrito.value = emptyList()
    }

    fun confirmarPedido(clienteNombre: String, onSuccess: (String) -> Unit) {
        if (clienteNombre.isBlank()) {
            _mensajeNotificacion.value = "Por favor ingresa tu nombre para el pedido"
            return
        }
        if (_carrito.value.isEmpty()) {
            _mensajeNotificacion.value = "El carrito está vacío"
            return
        }

        viewModelScope.launch {
            val itemsReq = _carrito.value.map { ItemPedidoRequest(it.producto.id, it.cantidad) }
            val request = CrearPedidoRequest(clienteNombre, itemsReq)

            val result = repository.crearPedido(request)
            result.onSuccess { pedido ->
                _pedidoActivo.value = pedido
                vaciarCarrito()
                _mensajeNotificacion.value = "¡Pedido registrado con éxito! Código: ${pedido.id}"
                iniciarPollingSeguimiento(pedido.id)
                onSuccess(pedido.id)
            }.onFailure {
                _mensajeNotificacion.value = "Error al enviar pedido: ${it.message}"
            }
        }
    }

    fun iniciarPollingSeguimiento(pedidoId: String) {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (true) {
                val result = repository.fetchPedidoPorId(pedidoId)
                result.onSuccess { pedidoActualizado ->
                    _pedidoActivo.value = pedidoActualizado
                }
                delay(6000)
            }
        }
    }

    fun simularAvanzarEstadoManual() {
        val actual = _pedidoActivo.value ?: return
        val siguienteEstado = when (actual.estado) {
            EstadoPedido.PENDIENTE -> EstadoPedido.EN_PREPARACION
            EstadoPedido.EN_PREPARACION -> EstadoPedido.LISTO
            EstadoPedido.LISTO -> EstadoPedido.ENTREGADO
            else -> EstadoPedido.ENTREGADO
        }
        _pedidoActivo.value = actual.copy(estado = siguienteEstado)
    }

    fun limpiarNotificacion() {
        _mensajeNotificacion.value = null
    }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
    }
}
