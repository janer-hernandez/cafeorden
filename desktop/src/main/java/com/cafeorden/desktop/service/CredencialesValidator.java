package com.cafeorden.desktop.service;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Revisa el formulario de registro con las mismas reglas de backend/app/usuarios.py.
 */
public final class CredencialesValidator {
    private static final Pattern NOMBRE = Pattern.compile("[a-z0-9][a-z0-9._-]{2,49}");
    private static final int CLAVE_MINIMA = 10;
    private static final int CLAVE_MAXIMA = 128;
    private static final int CARACTERES_DISTINTOS = 5;

    private CredencialesValidator() {
    }

    /**
     * Comprueba los datos de una cuenta nueva.
     *
     * @param usuario nombre de usuario
     * @param clave clave elegida
     * @param repeticion clave escrita por segunda vez
     * @throws IllegalArgumentException con un mensaje legible si algún dato no es válido
     */
    public static void validar(String usuario, String clave, String repeticion) {
        String nombre = usuario.strip().toLowerCase(Locale.ROOT);
        exigir(NOMBRE.matcher(nombre).matches(),
                "Usuario: de 3 a 50 letras sin tilde, números, puntos o guiones.");
        exigir(clave.length() >= CLAVE_MINIMA && clave.length() <= CLAVE_MAXIMA,
                "La clave debe tener entre 10 y 128 caracteres.");
        exigir(!clave.toLowerCase(Locale.ROOT).contains(nombre),
                "La clave no puede contener el nombre de usuario.");
        exigir(clave.chars().distinct().count() >= CARACTERES_DISTINTOS,
                "La clave debe usar al menos 5 caracteres distintos.");
        exigir(clave.equals(repeticion), "Las claves no coinciden.");
    }

    private static void exigir(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new IllegalArgumentException(mensaje);
        }
    }
}
