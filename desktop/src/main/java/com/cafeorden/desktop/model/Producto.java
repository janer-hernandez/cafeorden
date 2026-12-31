package com.cafeorden.desktop.model;

import com.google.gson.annotations.SerializedName;

/**
 * Modelo de producto del catálogo alineado con docs/openapi.yaml (RF-01, RF-02).
 */
public class Producto {
    private int id;
    private String nombre;
    private String descripcion;
    private String categoria;

    @SerializedName("precio_unitario")
    private double precioUnitario;

    private boolean disponible;
    private boolean activo = true;

    @SerializedName("imagen_url")
    private String imagenUrl;

    @SerializedName("actualizado_en")
    private String actualizadoEn;

    public Producto() {
    }

    public Producto(int id, String nombre, String categoria, double precioUnitario, boolean disponible) {
        this.id = id;
        this.nombre = nombre;
        this.categoria = categoria;
        this.precioUnitario = precioUnitario;
        this.disponible = disponible;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public double getPrecioUnitario() {
        return precioUnitario;
    }

    public void setPrecioUnitario(double precioUnitario) {
        this.precioUnitario = precioUnitario;
    }

    public boolean isDisponible() {
        return disponible;
    }

    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public String getImagenUrl() {
        return imagenUrl;
    }

    public void setImagenUrl(String imagenUrl) {
        this.imagenUrl = imagenUrl;
    }

    public String getActualizadoEn() {
        return actualizadoEn;
    }

    public void setActualizadoEn(String actualizadoEn) {
        this.actualizadoEn = actualizadoEn;
    }
}
