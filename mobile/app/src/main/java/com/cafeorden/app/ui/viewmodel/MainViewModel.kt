package com.cafeorden.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cafeorden.app.data.model.*
import com.cafeorden.app.data.remote.RetrofitClient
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

    private val _carrito = MutableStateFlow<List<ItemCarrito>>(emptyList())
    val carrito: StateFlow<List<ItemCarrito>> = _carrito.asStateFlow()

    private val _pedidoActual = MutableStateFlow<Pedido?>(null)
    val pedidoActual: StateFlow<Pedido?> = _pedidoActual.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _serverUrl = MutableStateFlow(RetrofitClient.getBaseUrl())
    val serverUrl: StateFlow<String> = _serverUrl.asStateFlow()

    private var pollingJob: Job? = null

    init {
        loadProductos()
    }

    fun updateServerUrl(newUrl: String) {
        RetrofitClient.setBaseUrl(newUrl)
        _serverUrl.value = RetrofitClient.getBaseUrl()
        loadProductos()
    }

    fun loadProductos() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.fetchProductos()
            result.onSuccess { _productos.value = it }
            _isLoading.value = false
        }
    }

    fun agregarAlCarrito(producto: Producto) {
        val currentList = _carrito.value.toMutableList()
        val index = currentList.indexOfFirst { it.producto.id == producto.id }
        if (index != -1) {
            currentList[index] = currentList[index].copy(cantidad = currentList[index].cantidad + 1)
        } else {
            currentList.add(ItemCarrito(producto, 1))
        }
        _carrito.value = currentList
    }

    fun eliminarDelCarrito(productoId: Int) {
        val currentList = _carrito.value.toMutableList()
        val index = currentList.indexOfFirst { it.producto.id == productoId }
        if (index != -1) {
            if (currentList[index].cantidad > 1) {
                currentList[index] = currentList[index].copy(cantidad = currentList[index].cantidad - 1)
            } else {
                currentList.removeAt(index)
            }
        }
        _carrito.value = currentList
    }

    fun vaciarCarrito() {
        _carrito.value = emptyList()
    }

    fun realizarPedido(cliente: String, mesa: String, onSuccess: () -> Unit) {
        if (_carrito.value.isEmpty()) return
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.crearPedido(cliente, mesa, _carrito.value)
            result.onSuccess { pedido ->
                _pedidoActual.value = pedido
                vaciarCarrito()
                iniciarPollingSeguimiento(pedido.id)
                onSuccess()
            }
            _isLoading.value = false
        }
    }

    fun iniciarPollingSeguimiento(pedidoId: Int) {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (true) {
                val result = repository.fetchPedido(pedidoId)
                result.onSuccess { pedido ->
                    _pedidoActual.value = pedido
                }
                delay(6000)
            }
        }
    }

    fun avanzarEstadoSimulado() {
        val actual = _pedidoActual.value ?: return
        val siguiente = actual.estado.siguienteEstado() ?: return
        _pedidoActual.value = actual.copy(estado = siguiente)
    }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
    }
}
