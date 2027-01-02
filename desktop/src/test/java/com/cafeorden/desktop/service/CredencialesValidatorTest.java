package com.cafeorden.desktop.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas de las reglas de registro (RF-18 de la ERS).
 */
class CredencialesValidatorTest {
    @Test
    void debeAceptarUnaCuentaValida() {
        assertDoesNotThrow(
                () -> CredencialesValidator.validar(" Ana.Gomez ", "cafe-con-leche", "cafe-con-leche"));
    }

    @ParameterizedTest
    @CsvSource({
        "an, cafe-con-leche, cafe-con-leche",
        "ana maria, cafe-con-leche, cafe-con-leche",
        "peña, cafe-con-leche, cafe-con-leche",
        "ana, corta, corta",
        "ana, aaaaaaaaaaaa, aaaaaaaaaaaa",
        "mariana, Mariana-2026, Mariana-2026",
        "ana, cafe-con-leche, cafe-sin-leche"
    })
    void debeRechazarDatosInvalidos(String usuario, String clave, String repeticion) {
        assertThrows(
                IllegalArgumentException.class,
                () -> CredencialesValidator.validar(usuario, clave, repeticion));
    }
}
