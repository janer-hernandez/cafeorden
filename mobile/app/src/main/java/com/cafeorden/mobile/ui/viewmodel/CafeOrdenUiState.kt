package com.cafeorden.mobile.ui.viewmodel

import com.cafeorden.mobile.data.model.Pedido
import com.cafeorden.mobile.data.model.Producto
import com.cafeorden.mobile.data.remote.ApiClientFactory

data class CartEntry(
    val producto: Producto,
    val cantidad: Int,
) {
    val subtotal: Double
        get() = producto.precioUnitario * cantidad
}

data class CafeOrdenUiState(
    val apiBaseUrl: String = ApiClientFactory.DEFAULT_EMULATOR_BASE_URL,
    val todosLosProductos: List<Producto> = emptyList(),
    val productosFiltrados: List<Producto> = emptyList(),
    val categorias: List<String> = emptyList(),
    val categoriaSeleccionada: String? = null,
    val soloDisponibles: Boolean = false,
    val carrito: Map<Int, CartEntry> = emptyMap(),
    val clienteNombre: String = "Cliente Móvil",
    val notasPedido: String = "",
    val ultimoPedidoCreado: Pedido? = null,
    val codigoSeguimiento: String = "",
    val pedidoEnSeguimiento: Pedido? = null,
    val isLoadingCatalogo: Boolean = false,
    val isSubmittingOrder: Boolean = false,
    val isTrackingLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
) {
    val totalCarrito: Double
        get() = carrito.values.sumOf { it.subtotal }

    val cantidadTotalItems: Int
        get() = carrito.values.sumOf { it.cantidad }
}
