package com.cafeorden.desktop.service;

import com.cafeorden.desktop.model.ProductoNuevo;
import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * Valida el formulario de producto antes de llamar a la API (RF-05 de la ERS).
 */
public final class ProductoValidator {
    private static final int MAX_NOMBRE = 100;
    private static final int MAX_CATEGORIA = 60;
    private static final int MAX_DESCRIPCION = 300;
    private static final BigDecimal PRECIO_MAXIMO = new BigDecimal("99999999");
    private static final Pattern PRECIO_COP =
            Pattern.compile("(\\d{1,3}(\\.\\d{3})+|\\d{1,9})(,\\d{1,2})?");

    private ProductoValidator() {
    }

    /**
     * Construye el producto a partir de los textos del formulario.
     *
     * @param nombre nombre del producto
     * @param descripcion descripción opcional
     * @param categoria categoría del producto
     * @param precio precio en formato colombiano, por ejemplo 8500, 8.500 u 8.500,50
     * @param disponible disponibilidad inicial, o null al editar
     * @return datos listos para enviar
     * @throws IllegalArgumentException con un mensaje legible si algún campo no es válido
     */
    public static ProductoNuevo validar(
            String nombre, String descripcion, String categoria, String precio, Boolean disponible) {
        return new ProductoNuevo(
                textoObligatorio("nombre", nombre, MAX_NOMBRE),
                textoConLimite("descripción", descripcion, MAX_DESCRIPCION),
                textoObligatorio("categoría", categoria, MAX_CATEGORIA),
                interpretarPrecio(precio),
                disponible);
    }

    private static String textoObligatorio(String campo, String valor, int maximo) {
        String limpio = textoConLimite(campo, valor, maximo);
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("Completa el campo " + campo + ".");
        }
        return limpio;
    }

    private static String textoConLimite(String campo, String valor, int maximo) {
        String limpio = valor == null ? "" : valor.strip();
        if (limpio.length() > maximo) {
            throw new IllegalArgumentException(
                    "El campo " + campo + " admite máximo " + maximo + " caracteres.");
        }
        return limpio;
    }

    private static BigDecimal interpretarPrecio(String texto) {
        String limpio = texto == null ? "" : texto.strip();
        if (!PRECIO_COP.matcher(limpio).matches()) {
            throw new IllegalArgumentException("Escribe el precio en pesos, por ejemplo 8500 u 8.500.");
        }
        BigDecimal precio = new BigDecimal(limpio.replace(".", "").replace(',', '.'));
        if (precio.signum() <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor que cero.");
        }
        if (precio.compareTo(PRECIO_MAXIMO) > 0) {
            throw new IllegalArgumentException("El precio no puede superar 99.999.999.");
        }
        return precio;
    }
}
