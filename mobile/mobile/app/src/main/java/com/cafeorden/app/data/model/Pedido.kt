package com.cafeorden.app.data.model

import com.google.gson.annotations.SerializedName

data class ItemPedidoDetalle(
    @SerializedName("productoId") val productoId: String,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("precio") val precio: Double,
    @SerializedName("cantidad") val cantidad: Int
)

data class Pedido(
    @SerializedName("id") val id: String,
    @SerializedName("clienteNombre") val clienteNombre: String,
    @SerializedName("estado") val estado: EstadoPedido,
    @SerializedName("items") val items: List<ItemPedidoDetalle> = emptyList(),
    @SerializedName("total") val total: Double = 0.0,
    @SerializedName("fechaCreacion") val fechaCreacion: String = ""
)
