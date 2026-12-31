package com.cafeorden.desktop.service;

import com.cafeorden.desktop.model.Rol;

/**
 * Define qué pantallas muestra cada rol. La API vuelve a comprobar el permiso en cada acción.
 */
public final class PermissionPolicy {
    private PermissionPolicy() {
    }

    public static boolean puedeGestionarProductos(Rol rol) {
        return rol == Rol.ADMINISTRADOR;
    }

    public static boolean puedeGestionarUsuarios(Rol rol) {
        return rol == Rol.ADMINISTRADOR;
    }

    public static boolean puedeGestionarPedidos(Rol rol) {
        return rol == Rol.OPERATIVO;
    }
}
