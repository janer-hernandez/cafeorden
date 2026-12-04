package com.cafeorden.desktop.ui;

import com.cafeorden.desktop.model.Producto;
import com.cafeorden.desktop.service.CafeOrdenApiClient;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Panel operativo de control de disponibilidad de productos del catálogo (RF-02).
 */
public class ProductosPanel extends JPanel {
    private static final String[] COLUMNAS = {
        "ID", "Nombre", "Categoría", "Precio Unitario", "Estado"
    };

    private final CafeOrdenApiClient apiClient;
    private final Consumer<String> statusUpdater;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JButton btnToggle;
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("es", "CO"));

    private List<Producto> productosActuales = new ArrayList<>();

    public ProductosPanel(CafeOrdenApiClient apiClient, Consumer<String> statusUpdater) {
        this.apiClient = apiClient;
        this.statusUpdater = statusUpdater;

        setLayout(new BorderLayout(10, 10));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        JButton btnRefrescar = new JButton("↻ Refrescar Catálogo");
        btnRefrescar.addActionListener(e -> refrescarAsync(false));
        toolbar.add(btnRefrescar);

        btnToggle = new JButton("Alternar Disponibilidad");
        btnToggle.setEnabled(false);
        btnToggle.addActionListener(e -> alternarDisponibilidadSeleccionado());
        toolbar.add(btnToggle);

        add(toolbar, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(COLUMNAS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(28);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizarBotonToggle();
            }
        });

        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    /**
     * Consulta los productos del catálogo en segundo plano.
     *
     * @param silencioso si es true, evita mostrar diálogos ante fallos temporales
     */
    public void refrescarAsync(boolean silencioso) {
        new SwingWorker<List<Producto>, Void>() {
            @Override
            protected List<Producto> doInBackground() throws Exception {
                return apiClient.listarProductos();
            }

            @Override
            protected void done() {
                try {
                    productosActuales = get();
                    renderTabla(productosActuales);
                    statusUpdater.accept("Catálogo sincronizado (" + productosActuales.size() + " productos)");
                } catch (Exception ex) {
                    String msg = extraerMensaje(ex);
                    statusUpdater.accept("Error al cargar catálogo: " + msg);
                    if (!silencioso) {
                        JOptionPane.showMessageDialog(
                                ProductosPanel.this,
                                msg,
                                "Error de conexión / API",
                                JOptionPane.WARNING_MESSAGE);
                    }
                }
            }
        }.execute();
    }

    private void renderTabla(List<Producto> productos) {
        int selectedId = obtenerProductoSeleccionado().map(Producto::getId).orElse(-1);
        tableModel.setRowCount(0);

        int rowToSelect = -1;
        for (int i = 0; i < productos.size(); i++) {
            Producto p = productos.get(i);
            tableModel.addRow(new Object[] {
                p.getId(),
                p.getNombre(),
                p.getCategoria(),
                currencyFormat.format(p.getPrecioUnitario()),
                p.isDisponible() ? "Disponible" : "Agotado"
            });
            if (p.getId() == selectedId) {
                rowToSelect = i;
            }
        }

        if (rowToSelect >= 0) {
            table.setRowSelectionInterval(rowToSelect, rowToSelect);
        }
        actualizarBotonToggle();
    }

    private Optional<Producto> obtenerProductoSeleccionado() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= productosActuales.size()) {
            return Optional.empty();
        }
        return Optional.of(productosActuales.get(row));
    }

    private void actualizarBotonToggle() {
        Optional<Producto> opt = obtenerProductoSeleccionado();
        if (opt.isEmpty()) {
            btnToggle.setEnabled(false);
            btnToggle.setText("Alternar Disponibilidad");
            return;
        }
        Producto prod = opt.get();
        btnToggle.setEnabled(true);
        btnToggle.setText(prod.isDisponible() ? "Marcar como Agotado" : "Marcar como Disponible");
    }

    private void alternarDisponibilidadSeleccionado() {
        Optional<Producto> opt = obtenerProductoSeleccionado();
        if (opt.isEmpty()) {
            return;
        }
        Producto prod = opt.get();
        boolean nuevoEstado = !prod.isDisponible();
        btnToggle.setEnabled(false);

        new SwingWorker<Producto, Void>() {
            @Override
            protected Producto doInBackground() throws Exception {
                return apiClient.actualizarDisponibilidad(prod.getId(), nuevoEstado);
            }

            @Override
            protected void done() {
                try {
                    Producto actualizado = get();
                    String estadoTexto = actualizado.isDisponible() ? "Disponible" : "Agotado";
                    statusUpdater.accept(
                            "Producto '" + actualizado.getNombre() + "' marcado como " + estadoTexto);
                    refrescarAsync(true);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(
                            ProductosPanel.this,
                            extraerMensaje(ex),
                            "Error al actualizar disponibilidad",
                            JOptionPane.ERROR_MESSAGE);
                    actualizarBotonToggle();
                }
            }
        }.execute();
    }

    private String extraerMensaje(Exception ex) {
        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
        return cause.getMessage() != null ? cause.getMessage() : "Error inesperado al comunicarse con la API.";
    }
}
