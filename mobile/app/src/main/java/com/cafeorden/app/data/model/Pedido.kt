package com.cafeorden.app.data.model

import com.google.gson.annotations.SerializedName

data class PedidoItemResponse(
    @SerializedName("producto") val producto: Producto,
    @SerializedName("cantidad") val cantidad: Int,
    @SerializedName("subtotal") val subtotal: Double
)

data class Pedido(
    @SerializedName("id") val id: Int,
    @SerializedName("cliente") val cliente: String,
    @SerializedName("mesa") val mesa: String,
    @SerializedName("estado") val estado: EstadoPedido,
    @SerializedName("total") val total: Double,
    @SerializedName("items") val items: List<PedidoItemResponse> = emptyList(),
    @SerializedName("fecha_creacion") val fechaCreacion: String? = null
)
