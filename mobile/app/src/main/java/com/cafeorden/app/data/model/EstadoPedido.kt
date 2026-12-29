package com.cafeorden.app.data.model

import com.google.gson.annotations.SerializedName

enum class EstadoPedido(val descripcion: String) {
    @SerializedName("PENDIENTE")
    PENDIENTE("Pendiente"),

    @SerializedName("EN_PREPARACION")
    EN_PREPARACION("En Preparación"),

    @SerializedName("LISTO")
    LISTO("Listo para Entrega"),

    @SerializedName("ENTREGADO")
    ENTREGADO("Entregado");

    fun siguienteEstado(): EstadoPedido? {
        return when (this) {
            PENDIENTE -> EN_PREPARACION
            EN_PREPARACION -> LISTO
            LISTO -> ENTREGADO
            ENTREGADO -> null
        }
    }
}
