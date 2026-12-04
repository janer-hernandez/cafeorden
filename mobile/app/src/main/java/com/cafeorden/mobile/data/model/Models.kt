package com.cafeorden.mobile.data.model

import com.google.gson.annotations.SerializedName

enum class EstadoPedido(
    val etiqueta: String,
    val paso: Int,
) {
    PENDIENTE("Pendiente", 1),
    EN_PREPARACION("En preparación", 2),
    LISTO("Listo", 3),
    ENTREGADO("Entregado", 4),
}

data class Producto(
    val id: Int,
    val nombre: String,
    val descripcion: String = "",
    val categoria: String,
    @SerializedName("precio_unitario")
    val precioUnitario: Double,
    val disponible: Boolean,
    @SerializedName("imagen_url")
    val imagenUrl: String? = null,
    @SerializedName("actualizado_en")
    val actualizadoEn: String? = null,
)

data class PedidoItemCreate(
    @SerializedName("producto_id")
    val productoId: Int,
    val cantidad: Int,
)

data class PedidoCreate(
    @SerializedName("cliente_nombre")
    val clienteNombre: String,
    val notas: String? = null,
    val items: List<PedidoItemCreate>,
)

data class PedidoItem(
    @SerializedName("producto_id")
    val productoId: Int,
    @SerializedName("producto_nombre")
    val productoNombre: String,
    @SerializedName("precio_unitario")
    val precioUnitario: Double,
    val cantidad: Int,
    val subtotal: Double,
)

data class Pedido(
    val id: Int,
    val codigo: String,
    @SerializedName("cliente_nombre")
    val clienteNombre: String,
    val notas: String? = null,
    val estado: EstadoPedido,
    val items: List<PedidoItem> = emptyList(),
    val total: Double,
    @SerializedName("creado_en")
    val creadoEn: String? = null,
    @SerializedName("actualizado_en")
    val actualizadoEn: String? = null,
)

data class ErrorDetail(
    val field: String = "",
    val reason: String = "",
)

data class ApiErrorResponse(
    val code: String? = null,
    val message: String? = null,
    val details: List<ErrorDetail> = emptyList(),
)
