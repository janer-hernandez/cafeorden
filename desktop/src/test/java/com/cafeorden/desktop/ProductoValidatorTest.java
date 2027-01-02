package com.cafeorden.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.cafeorden.desktop.model.ProductoNuevo;
import com.cafeorden.desktop.service.ProductoValidator;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas de validación del formulario de producto (RF-05 de la ERS).
 */
class ProductoValidatorTest {

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {"8500; 8500", "8.500; 8500", "1.250.000; 1250000", "8.500,50; 8500.50"})
    void debeInterpretarPreciosEnFormatoColombiano(String texto, BigDecimal esperado) {
        assertEquals(esperado, validarPrecio(texto).precioUnitario());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "0", "-100", "gratis", "8.5", "8500.50", "85.00", "999.999.999"})
    void debeRechazarPreciosInvalidosOAmbiguos(String texto) {
        assertThrows(IllegalArgumentException.class, () -> validarPrecio(texto));
    }

    @Test
    void debeExigirNombreYCategoria() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ProductoValidator.validar("  ", "", "Panadería", "4500", true));
        assertThrows(
                IllegalArgumentException.class,
                () -> ProductoValidator.validar("Pandebono", "", " ", "4500", true));
    }

    @Test
    void debeRechazarNombreDeMasDeCienCaracteres() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ProductoValidator.validar("a".repeat(101), "", "Panadería", "4500", true));
    }

    private static ProductoNuevo validarPrecio(String precio) {
        return ProductoValidator.validar(" Pandebono ", null, "Panadería", precio, true);
    }
}
