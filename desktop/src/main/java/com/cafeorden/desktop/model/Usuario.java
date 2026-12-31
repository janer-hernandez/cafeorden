package com.cafeorden.desktop.model;

/**
 * Cuenta de usuario según el contrato de la API; nunca incluye la clave (RF-18 de la ERS).
 */
public record Usuario(int id, String nombre, Rol rol, boolean activo) {
}
