package com.cafeorden.desktop.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.ZoneId;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * La hora del pedido se muestra en la zona del equipo (RF-15 de la ERS).
 */
class DetallePedidoDialogTest {
    @ParameterizedTest
    @ValueSource(strings = {
        "2026-12-30T01:30:00.123456", "2026-12-30T01:30:00Z", "2026-12-29T20:30:00-05:00"
    })
    void debeConvertirDeUtcAHoraLocal(String utc) {
        assertEquals("29/12/2026 20:30", DetallePedidoDialog.fechaLocal(utc, ZoneId.of("America/Bogota")));
    }
}
