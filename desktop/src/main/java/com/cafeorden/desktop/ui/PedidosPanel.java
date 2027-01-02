package com.cafeorden.desktop.ui;

import com.cafeorden.desktop.model.EstadoPedido;
import com.cafeorden.desktop.model.Pedido;
import com.cafeorden.desktop.service.CafeOrdenApiClient;
import com.cafeorden.desktop.service.EstadoPedidoService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Panel operativo de Cola de Pedidos Activos con avance secuencial en un clic (RF-04).
 */
public class PedidosPanel extends JPanel {
    private static final String FILTRO_TODOS = "Todos los estados";
    private static final String[] COLUMNAS = {
        "ID", "Código", "Cliente", "Ítems", "Total", "Estado Actual", "Siguiente Paso"
    };

    private final CafeOrdenApiClient apiClient;
    private final EstadoPedidoService estadoService;
    private final Consumer<String> statusUpdater;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JComboBox<String> filtroEstado;
    private final JButton btnAvanzar;
    private final JButton btnDetalle;
    private final JButton btnRefrescar;
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("es", "CO"));

    private List<Pedido> pedidosActuales = new ArrayList<>();

    public PedidosPanel(CafeOrdenApiClient apiClient, Consumer<String> statusUpdater) {
        this.apiClient = apiClient;
        this.estadoService = new EstadoPedidoService();
        this.statusUpdater = statusUpdater;

        setLayout(new BorderLayout());

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 12));
        toolbar.add(new JLabel("Filtrar estado:"));
        filtroEstado = new JComboBox<>(new String[] {
            FILTRO_TODOS,
            EstadoPedido.PENDIENTE.name(),
            EstadoPedido.EN_PREPARACION.name(),
            EstadoPedido.LISTO.name(),
            EstadoPedido.ENTREGADO.name()
        });
        filtroEstado.addActionListener(e -> refrescarAsync(false));
        Estilo.lista(filtroEstado);
        toolbar.add(filtroEstado);

        btnRefrescar = Boton.secundario("↻ Refrescar");
        btnRefrescar.addActionListener(e -> refrescarAsync(false));
        toolbar.add(btnRefrescar);

        btnAvanzar = Boton.principal("Avanzar Estado");
        btnAvanzar.setEnabled(false);
        btnAvanzar.addActionListener(e -> avanzarSeleccionado());
        toolbar.add(btnAvanzar);

        btnDetalle = Boton.secundario("Ver detalle");
        btnDetalle.setEnabled(false);
        btnDetalle.addActionListener(e -> obtenerPedidoSeleccionado().ifPresent(pedido ->
                DetallePedidoDialog.mostrar(SwingUtilities.getWindowAncestor(this), pedido)));
        toolbar.add(btnDetalle);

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
                actualizarBotonAvance();
            }
        });

        add(Estilo.tabla(table), BorderLayout.CENTER);
        table.getColumn("Estado Actual").setMinWidth(160);
        table.getColumn("Ítems").setPreferredWidth(170);
    }

    /**
     * Consulta los pedidos desde el backend en segundo plano sin bloquear el hilo de UI.
     *
     * @param silencioso si es true (polling automático), evita mostrar diálogos repetitivos
     */
    public void refrescarAsync(boolean silencioso) {
        String seleccionado = (String) filtroEstado.getSelectedItem();
        EstadoPedido filtro = FILTRO_TODOS.equals(seleccionado) || seleccionado == null
                ? null
                : EstadoPedido.valueOf(seleccionado);

        new SwingWorker<List<Pedido>, Void>() {
            @Override
            protected List<Pedido> doInBackground() throws Exception {
                return apiClient.listarPedidos(filtro);
            }

            @Override
            protected void done() {
                try {
                    mostrarPedidos(get());
                    statusUpdater.accept("Pedidos sincronizados (" + pedidosActuales.size() + ")");
                } catch (Exception ex) {
                    String msg = MensajesError.extraer(ex);
                    statusUpdater.accept("Error al consultar pedidos: " + msg);
                    if (!silencioso) {
                        JOptionPane.showMessageDialog(
                                PedidosPanel.this,
                                msg,
                                "Error de conexión / API",
                                JOptionPane.WARNING_MESSAGE);
                    }
                }
            }
        }.execute();
    }

    void mostrarPedidos(List<Pedido> pedidos) {
        // El id se lee antes de reemplazar la lista: la fila seleccionada corresponde a la anterior.
        int selectedId = obtenerPedidoSeleccionado().map(Pedido::getId).orElse(-1);
        pedidosActuales = pedidos;
        renderTabla(pedidos, selectedId);
    }

    private void renderTabla(List<Pedido> pedidos, int selectedId) {
        tableModel.setRowCount(0);

        int rowToSelect = -1;
        for (int i = 0; i < pedidos.size(); i++) {
            Pedido p = pedidos.get(i);
            String resumenItems = p.getItems().stream()
                    .map(item -> item.getCantidad() + "x " + item.getProductoNombre())
                    .collect(Collectors.joining(", "));
            String siguiente = estadoService.obtenerSiguienteEstado(p.getEstado())
                    .map(EstadoPedido::getEtiqueta)
                    .orElse("Finalizado (inmutable)");

            tableModel.addRow(new Object[] {
                p.getId(),
                p.getCodigo(),
                p.getClienteNombre(),
                resumenItems,
                currencyFormat.format(p.getTotal()),
                p.getEstado().name(),
                siguiente
            });

            if (p.getId() == selectedId) {
                rowToSelect = i;
            }
        }

        if (rowToSelect >= 0) {
            table.setRowSelectionInterval(rowToSelect, rowToSelect);
        }
        actualizarBotonAvance();
    }

    Optional<Pedido> obtenerPedidoSeleccionado() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= pedidosActuales.size()) {
            return Optional.empty();
        }
        return Optional.of(pedidosActuales.get(row));
    }

    void seleccionarFila(int fila) {
        table.setRowSelectionInterval(fila, fila);
    }

    private void actualizarBotonAvance() {
        Optional<Pedido> optPedido = obtenerPedidoSeleccionado();
        btnDetalle.setEnabled(optPedido.isPresent());
        if (optPedido.isEmpty()) {
            btnAvanzar.setEnabled(false);
            btnAvanzar.setText("Avanzar Estado");
            return;
        }
        Pedido pedido = optPedido.get();
        Optional<EstadoPedido> siguiente = estadoService.obtenerSiguienteEstado(pedido.getEstado());
        if (siguiente.isEmpty()) {
            btnAvanzar.setEnabled(false);
            btnAvanzar.setText("Pedido ENTREGADO");
        } else {
            btnAvanzar.setEnabled(true);
            btnAvanzar.setText("Avanzar a " + siguiente.get().name());
        }
    }

    private void avanzarSeleccionado() {
        Optional<Pedido> optPedido = obtenerPedidoSeleccionado();
        if (optPedido.isEmpty()) {
            return;
        }
        Pedido pedido = optPedido.get();
        Optional<EstadoPedido> siguiente = estadoService.obtenerSiguienteEstado(pedido.getEstado());
        if (siguiente.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "El pedido " + pedido.getCodigo() + " ya se encuentra ENTREGADO.",
                    "Estado terminal (RF-04)",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        btnAvanzar.setEnabled(false);
        EstadoPedido destino = siguiente.get();

        new SwingWorker<Pedido, Void>() {
            @Override
            protected Pedido doInBackground() throws Exception {
                return apiClient.actualizarEstadoPedido(pedido.getId(), pedido.getEstado(), destino);
            }

            @Override
            protected void done() {
                try {
                    Pedido actualizado = get();
                    statusUpdater.accept("Pedido " + actualizado.getCodigo()
                            + " actualizado a " + actualizado.getEstado().name());
                    refrescarAsync(true);
                } catch (Exception ex) {
                    MensajesError.mostrar(PedidosPanel.this, ex, "No se pudo avanzar el estado");
                    actualizarBotonAvance();
                }
            }
        }.execute();
    }
}
