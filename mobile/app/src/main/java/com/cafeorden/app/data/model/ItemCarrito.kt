package com.cafeorden.app.data.model

data class ItemCarrito(
    val producto: Producto,
    var cantidad: Int = 1
) {
    val subtotal: Double
        get() = producto.precio * cantidad
}

data class CrearPedidoRequest(
    val cliente: String,
    val mesa: String,
    val items: List<ItemPedidoRequest>
)

data class ItemPedidoRequest(
    val producto_id: Int,
    val cantidad: Int
)
