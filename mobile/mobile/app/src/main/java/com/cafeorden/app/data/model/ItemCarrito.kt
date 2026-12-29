package com.cafeorden.app.data.model

data class ItemCarrito(
    val producto: Producto,
    var cantidad: Int
) {
    val subtotal: Double
        get() = producto.precio * cantidad
}

data class ItemPedidoRequest(
    val productoId: String,
    val cantidad: Int
)

data class CrearPedidoRequest(
    val clienteNombre: String,
    val items: List<ItemPedidoRequest>
)
