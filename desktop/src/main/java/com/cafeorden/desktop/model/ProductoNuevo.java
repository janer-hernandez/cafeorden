package com.cafeorden.desktop.model;

import com.google.gson.annotations.SerializedName;
import java.math.BigDecimal;

/**
 * Datos de un producto para registrarlo o editarlo (RF-05 y RF-06 de la ERS).
 *
 * @param disponible disponibilidad inicial; null al editar, porque se cambia con otra operación
 *     y Gson omite los campos nulos
 */
public record ProductoNuevo(
        String nombre,
        String descripcion,
        String categoria,
        @SerializedName("precio_unitario") BigDecimal precioUnitario,
        Boolean disponible) {
}
