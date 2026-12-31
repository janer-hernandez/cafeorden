package com.cafeorden.desktop.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.cafeorden.desktop.service.ProductoValidator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * El precio que se carga al editar debe poder guardarse sin cambios (RF-06 de la ERS).
 */
class ProductoDialogTest {
    @ParameterizedTest
    @ValueSource(doubles = {8500, 100, 12500.5, 99999999})
    void elPrecioCargadoVuelveAlMismoValor(double precio) {
        String texto = ProductoDialog.textoPrecio(precio);

        assertEquals(precio, ProductoValidator.validar("X", "", "Y", texto, null)
                .precioUnitario().doubleValue());
    }
}
