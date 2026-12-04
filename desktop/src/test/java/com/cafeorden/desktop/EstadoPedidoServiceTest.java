package com.cafeorden.desktop;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cafeorden.desktop.model.EstadoPedido;
import com.cafeorden.desktop.service.EstadoPedidoService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas unitarias exhaustivas de la máquina de estados RF-04 en el cliente Desktop.
 */
class EstadoPedidoServiceTest {
    private EstadoPedidoService service;

    @BeforeEach
    void setUp() {
        service = new EstadoPedidoService();
    }

    @ParameterizedTest
    @CsvSource({
        "PENDIENTE, EN_PREPARACION",
        "EN_PREPARACION, LISTO",
        "LISTO, ENTREGADO"
    })
    void debePermitirLasTresTransicionesSecuencialesValidas(
            EstadoPedido actual,
            EstadoPedido destino) {
        assertTrue(service.esTransicionValida(actual, destino));
        assertDoesNotThrow(() -> service.validarTransicion(actual, destino));
    }

    @ParameterizedTest
    @CsvSource({
        "PENDIENTE, PENDIENTE",
        "PENDIENTE, LISTO",
        "PENDIENTE, ENTREGADO",
        "EN_PREPARACION, PENDIENTE",
        "EN_PREPARACION, EN_PREPARACION",
        "EN_PREPARACION, ENTREGADO",
        "LISTO, PENDIENTE",
        "LISTO, EN_PREPARACION",
        "LISTO, LISTO",
        "ENTREGADO, PENDIENTE",
        "ENTREGADO, EN_PREPARACION",
        "ENTREGADO, LISTO",
        "ENTREGADO, ENTREGADO"
    })
    void debeRechazarTodasLasTransicionesInvalidasDeLaMatriz(
            EstadoPedido actual,
            EstadoPedido destino) {
        assertFalse(service.esTransicionValida(actual, destino));
        assertThrows(IllegalStateException.class, () -> service.validarTransicion(actual, destino));
    }

    @Test
    void debeObtenerSiguienteEstadoCorrectoYRetornarVacioEnEntregado() {
        assertEquals(Optional.of(EstadoPedido.EN_PREPARACION),
                service.obtenerSiguienteEstado(EstadoPedido.PENDIENTE));
        assertEquals(Optional.of(EstadoPedido.LISTO),
                service.obtenerSiguienteEstado(EstadoPedido.EN_PREPARACION));
        assertEquals(Optional.of(EstadoPedido.ENTREGADO),
                service.obtenerSiguienteEstado(EstadoPedido.LISTO));
        assertEquals(Optional.empty(), service.obtenerSiguienteEstado(EstadoPedido.ENTREGADO));
        assertEquals(Optional.empty(), service.obtenerSiguienteEstado(null));
    }

    @Test
    void debeRechazarEstadosNulos() {
        assertFalse(service.esTransicionValida(null, EstadoPedido.EN_PREPARACION));
        assertFalse(service.esTransicionValida(EstadoPedido.PENDIENTE, null));
        assertThrows(IllegalArgumentException.class,
                () -> service.validarTransicion(null, EstadoPedido.LISTO));
    }
}
