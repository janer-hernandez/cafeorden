package com.cafeorden.desktop.model;

import com.google.gson.annotations.SerializedName;

/**
 * Sesión abierta. El token solo vive en memoria.
 */
public record Sesion(
        String token,
        String usuario,
        Rol rol,
        @SerializedName("expira_en_segundos") int expiraEnSegundos) {

    /** Omite el token para que nunca termine en un registro o mensaje. */
    @Override
    public String toString() {
        return "Sesion[usuario=" + usuario + ", rol=" + rol + "]";
    }
}
