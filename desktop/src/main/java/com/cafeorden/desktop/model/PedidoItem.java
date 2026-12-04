package com.cafeorden.desktop.model;

import com.google.gson.annotations.SerializedName;

/**
 * Ítem individual de un pedido según contrato OpenAPI.
 */
public class PedidoItem {
    @SerializedName("producto_id")
    private int productoId;

    @SerializedName("producto_nombre")
    private String productoNombre;

    @SerializedName("precio_unitario")
    private double precioUnitario;

    private int cantidad;
    private double subtotal;

    public int getProductoId() {
        return productoId;
    }

    public void setProductoId(int productoId) {
        this.productoId = productoId;
    }

    public String getProductoNombre() {
        return productoNombre;
    }

    public void setProductoNombre(String productoNombre) {
        this.productoNombre = productoNombre;
    }

    public double getPrecioUnitario() {
        return precioUnitario;
    }

    public void setPrecioUnitario(double precioUnitario) {
        this.precioUnitario = precioUnitario;
    }

    public int getCantidad() {
        return cantidad;
    }

    public void setCantidad(int cantidad) {
        this.cantidad = cantidad;
    }

    public double getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(double subtotal) {
        this.subtotal = subtotal;
    }
}
