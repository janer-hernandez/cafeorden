package com.cafeorden.app.data.model

enum class EstadoPedido {
    PENDIENTE,
    EN_PREPARACION,
    LISTO,
    ENTREGADO,
    CANCELADO;

    fun getEtiqueta(): String = when (this) {
        PENDIENTE -> "Pendiente de Confirmación"
        EN_PREPARACION -> "En Preparación por Barista"
        LISTO -> "¡Listo para Recoger!"
        ENTREGADO -> "Pedido Entregado"
        CANCELADO -> "Pedido Cancelado"
    }

    fun getPasoProgreso(): Float = when (this) {
        PENDIENTE -> 0.25f
        EN_PREPARACION -> 0.50f
        LISTO -> 0.75f
        ENTREGADO -> 1.0f
        CANCELADO -> 0.0f
    }
}
