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
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Panel para registrar, editar, desactivar (RF-05 a RF-07 de la ERS), agotar y eliminar productos.
 */
public class ProductosPanel extends JPanel {
    private static final String[] COLUMNAS = {
        "ID", "Nombre", "Categoría", "Precio Unitario", "Estado"
    };

    private final CafeOrdenApiClient apiClient;
    private final Consumer<String> statusUpdater;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JButton btnEditar;
    private final JButton btnToggle;
    private final JButton btnActivo;
    private final JButton btnEliminar;
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("es", "CO"));

    private List<Producto> productosActuales = new ArrayList<>();
    private int idPorSeleccionar = -1;

    public ProductosPanel(CafeOrdenApiClient apiClient, Consumer<String> statusUpdater) {
        this.apiClient = apiClient;
        this.statusUpdater = statusUpdater;

        setLayout(new BorderLayout());

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 12));
        JButton btnRefrescar = Boton.secundario("↻ Refrescar");
        btnRefrescar.addActionListener(e -> refrescarAsync(false));
        toolbar.add(btnRefrescar);

        JButton btnRegistrar = Boton.principal("Registrar");
        btnRegistrar.addActionListener(e -> registrarProducto());
        toolbar.add(btnRegistrar);

        btnEditar = Boton.secundario("Editar");
        btnEditar.addActionListener(e -> obtenerProductoSeleccionado().ifPresent(this::editarProducto));
        toolbar.add(btnEditar);

        btnToggle = Boton.secundario("Alternar Disponibilidad");
        btnToggle.addActionListener(e -> alternarDisponibilidadSeleccionado());
        toolbar.add(btnToggle);

        btnActivo = Boton.secundario("Desactivar");
        btnActivo.addActionListener(e -> obtenerProductoSeleccionado().ifPresent(this::cambiarActivo));
        toolbar.add(btnActivo);

        btnEliminar = Boton.secundario("Eliminar");
        btnEliminar.addActionListener(e -> obtenerProductoSeleccionado().ifPresent(this::eliminarProducto));
        toolbar.add(btnEliminar);

        add(toolbar, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(COLUMNAS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizarBotones();
            }
        });

        add(Estilo.tabla(table), BorderLayout.CENTER);
        actualizarBotones();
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
                    mostrarProductos(get());
                    statusUpdater.accept("Catálogo sincronizado (" + productosActuales.size() + " productos)");
                } catch (Exception ex) {
                    String msg = MensajesError.extraer(ex);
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

    private void mostrarProductos(List<Producto> productos) {
        // El id se lee antes de reemplazar la lista: la fila seleccionada corresponde a la anterior.
        int selectedId = obtenerProductoSeleccionado().map(Producto::getId).orElse(-1);
        if (idPorSeleccionar >= 0) {
            selectedId = idPorSeleccionar;
            idPorSeleccionar = -1;
        }
        productosActuales = productos;
        renderTabla(productos, selectedId);
    }

    private void renderTabla(List<Producto> productos, int selectedId) {
        tableModel.setRowCount(0);

        int rowToSelect = -1;
        for (int i = 0; i < productos.size(); i++) {
            Producto p = productos.get(i);
            tableModel.addRow(new Object[] {
                p.getId(),
                p.getNombre(),
                p.getCategoria(),
                currencyFormat.format(p.getPrecioUnitario()),
                estado(p)
            });
            if (p.getId() == selectedId) {
                rowToSelect = i;
            }
        }

        if (rowToSelect >= 0) {
            table.setRowSelectionInterval(rowToSelect, rowToSelect);
            table.scrollRectToVisible(table.getCellRect(rowToSelect, 0, true));
        }
        actualizarBotones();
    }

    private static String estado(Producto producto) {
        if (!producto.isActivo()) {
            return "Desactivado";
        }
        return producto.isDisponible() ? "Disponible" : "Agotado";
    }

    private Optional<Producto> obtenerProductoSeleccionado() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= productosActuales.size()) {
            return Optional.empty();
        }
        return Optional.of(productosActuales.get(row));
    }

    private void actualizarBotones() {
        Optional<Producto> opt = obtenerProductoSeleccionado();
        btnEditar.setEnabled(opt.isPresent());
        btnEliminar.setEnabled(opt.isPresent());
        btnActivo.setEnabled(opt.isPresent());
        btnActivo.setText(opt.map(Producto::isActivo).orElse(true) ? "Desactivar" : "Activar");
        if (opt.isEmpty()) {
            btnToggle.setEnabled(false);
            btnToggle.setText("Alternar Disponibilidad");
            return;
        }
        Producto prod = opt.get();
        btnToggle.setEnabled(true);
        btnToggle.setText(prod.isDisponible() ? "Marcar como Agotado" : "Marcar como Disponible");
    }

    private void registrarProducto() {
        abrirFormulario(null, apiClient::crearProducto, "registrado");
    }

    private void editarProducto(Producto producto) {
        abrirFormulario(
                producto, datos -> apiClient.editarProducto(producto.getId(), datos), "actualizado");
    }

    private void abrirFormulario(Producto original, ProductoDialog.Guardado guardado, String accion) {
        List<String> categorias = productosActuales.stream()
                .map(Producto::getCategoria)
                .distinct()
                .sorted()
                .toList();
        Producto resultado = new ProductoDialog(categorias, original, guardado)
                .mostrar(SwingUtilities.getWindowAncestor(this));
        if (resultado != null) {
            idPorSeleccionar = resultado.getId();
            statusUpdater.accept("Producto '" + resultado.getNombre() + "' " + accion);
            refrescarAsync(true);
        }
    }

    private void cambiarActivo(Producto producto) {
        Tarea.ejecutar(
                () -> apiClient.cambiarActivo(producto.getId(), !producto.isActivo()),
                actualizado -> {
                    statusUpdater.accept("Producto '" + actualizado.getNombre() + "' "
                            + (actualizado.isActivo() ? "activado" : "desactivado"));
                    refrescarAsync(true);
                },
                ex -> MensajesError.mostrar(this, ex, "No se pudo cambiar el producto"));
    }

    private void eliminarProducto(Producto producto) {
        String pregunta = "¿Eliminar '" + producto.getNombre() + "' del catálogo? No se puede deshacer.";
        if (!MensajesError.confirmar(this, pregunta, "Eliminar")) {
            return;
        }
        Tarea.ejecutar(
                () -> {
                    apiClient.eliminarProducto(producto.getId());
                    return producto.getNombre();
                },
                nombre -> {
                    statusUpdater.accept("Producto '" + nombre + "' eliminado");
                    refrescarAsync(true);
                },
                ex -> {
                    MensajesError.mostrar(this, ex, "No se eliminó el producto");
                    refrescarAsync(true);
                });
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
                    MensajesError.mostrar(ProductosPanel.this, ex, "Error al actualizar disponibilidad");
                    actualizarBotones();
                }
            }
        }.execute();
    }
}
