package com.cafeorden.desktop.ui;

import com.cafeorden.desktop.model.Pedido;
import com.cafeorden.desktop.model.PedidoItem;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.List;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.table.DefaultTableModel;

/**
 * Muestra productos, cantidades y total de un pedido (RF-15 de la ERS); solo lectura.
 */
final class DetallePedidoDialog {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private DetallePedidoDialog() {
    }

    static void mostrar(Window padre, Pedido pedido) {
        JDialog dialogo = new JDialog(padre, "CaféOrden", Dialog.ModalityType.APPLICATION_MODAL);
        JButton cerrar = Boton.principal("Cerrar");
        cerrar.addActionListener(e -> dialogo.dispose());
        dialogo.getRootPane().setDefaultButton(cerrar);
        dialogo.getRootPane().registerKeyboardAction(
                e -> dialogo.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        JPanel contenido = new JPanel(new BorderLayout());
        contenido.add(Estilo.encabezado("Pedido " + pedido.getCodigo()), BorderLayout.NORTH);
        contenido.add(crearDetalle(pedido, cerrar), BorderLayout.CENTER);
        dialogo.setContentPane(contenido);
        dialogo.pack();
        dialogo.setLocationRelativeTo(padre);
        dialogo.setVisible(true);
    }

    private static JPanel crearDetalle(Pedido pedido, JButton cerrar) {
        NumberFormat pesos = NumberFormat.getCurrencyInstance(new Locale("es", "CO"));
        JPanel columna = Estilo.columna();
        // Un área de texto nunca interpreta HTML, y el cliente y las notas vienen de la web.
        JTextArea datos = new JTextArea(resumen(pedido), 0, 44);
        datos.setFont(Estilo.fuente(Font.PLAIN, 14));
        datos.setLineWrap(true);
        datos.setWrapStyleWord(true);
        datos.setEditable(false);
        datos.setFocusable(false);
        Estilo.agregar(columna, datos, 8);

        JScrollPane tabla = Estilo.tabla(crearTabla(pedido.getItems(), pesos));
        tabla.setPreferredSize(new Dimension(560, 200));
        Estilo.agregar(columna, tabla, 14);
        Estilo.agregar(columna, Estilo.titulo("Total: " + pesos.format(pedido.getTotal())), 14);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        botones.add(cerrar);
        Estilo.agregar(columna, botones, 10);
        return columna;
    }

    private static JTable crearTabla(List<PedidoItem> items, NumberFormat pesos) {
        DefaultTableModel modelo = new DefaultTableModel(
                new String[] {"Cant.", "Producto", "Precio", "Subtotal"}, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        for (PedidoItem item : items) {
            modelo.addRow(new Object[] {
                item.getCantidad(),
                item.getProductoNombre(),
                pesos.format(item.getPrecioUnitario()),
                pesos.format(item.getSubtotal())});
        }
        JTable tabla = new JTable(modelo);
        tabla.getColumn("Producto").setPreferredWidth(220);
        tabla.setFocusable(false);
        return tabla;
    }

    static String resumen(Pedido pedido) {
        String notas = pedido.getNotas() == null || pedido.getNotas().isBlank()
                ? "Sin notas" : pedido.getNotas();
        return "Cliente: " + pedido.getClienteNombre()
                + "\nEstado: " + pedido.getEstado().getEtiqueta()
                + "\nCreado: " + fechaLocal(pedido.getCreadoEn(), ZoneId.systemDefault())
                + "\nNotas: " + notas;
    }

    /** SQLite entrega la hora en UTC sin indicarlo; PostgreSQL incluye la diferencia horaria. */
    static String fechaLocal(String fecha, ZoneId zona) {
        TemporalAccessor momento = DateTimeFormatter.ISO_DATE_TIME.parseBest(
                fecha, OffsetDateTime::from, LocalDateTime::from);
        OffsetDateTime conZona = momento instanceof LocalDateTime sinZona
                ? sinZona.atOffset(ZoneOffset.UTC)
                : (OffsetDateTime) momento;
        return conZona.atZoneSameInstant(zona).format(FECHA);
    }
}
