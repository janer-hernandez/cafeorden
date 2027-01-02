package com.cafeorden.desktop.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cafeorden.desktop.model.EstadoPedido;
import com.cafeorden.desktop.model.Pedido;
import com.cafeorden.desktop.service.CafeOrdenApiClient;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.plaf.basic.BasicHTML;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de la selección en la cola de pedidos durante el polling (RF-16 de la ERS).
 */
class PedidosPanelTest {
    private PedidosPanel panel;

    @BeforeEach
    void setUp() {
        panel = new PedidosPanel(new CafeOrdenApiClient("http://127.0.0.1:1"), mensaje -> { });
    }

    @Test
    void debeConservarElPedidoSeleccionadoCuandoLlegaUnoNuevo() {
        panel.mostrarPedidos(List.of(pedido(1)));
        panel.seleccionarFila(0);

        panel.mostrarPedidos(List.of(pedido(2), pedido(1)));

        assertEquals(1, panel.obtenerPedidoSeleccionado().orElseThrow().getId());
    }

    @Test
    void debeQuitarLaSeleccionSiElPedidoYaNoEstaEnLaLista() {
        panel.mostrarPedidos(List.of(pedido(1)));
        panel.seleccionarFila(0);

        panel.mostrarPedidos(List.of(pedido(2)));

        assertTrue(panel.obtenerPedidoSeleccionado().isEmpty());
    }

    @Test
    void debeMostrarComoTextoElHtmlQueEscribaUnCliente() {
        JTable tabla = new JTable(new Object[][] {{1, "<html><b>x</b>"}}, new Object[] {"ID", "Cliente"});
        Estilo.tabla(tabla);

        JComponent celda = (JComponent) tabla.prepareRenderer(tabla.getCellRenderer(0, 1), 0, 1);

        assertNull(celda.getClientProperty(BasicHTML.propertyKey));
    }

    private static Pedido pedido(int id) {
        Pedido pedido = new Pedido();
        pedido.setId(id);
        pedido.setCodigo("ORD-000" + id);
        pedido.setEstado(EstadoPedido.PENDIENTE);
        return pedido;
    }
}
