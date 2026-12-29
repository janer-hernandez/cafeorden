package com.cafeorden.app.data.model

import com.google.gson.annotations.SerializedName

data class Producto(
    @SerializedName("id") val id: String,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("descripcion") val descripcion: String,
    @SerializedName("precio") val precio: Double,
    @SerializedName("categoria") val categoria: String = "General",
    @SerializedName("disponible") val disponible: Boolean = true,
    @SerializedName("imagenUrl") val imagenUrl: String? = null
)
