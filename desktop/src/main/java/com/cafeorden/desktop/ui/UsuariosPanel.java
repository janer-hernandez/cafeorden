package com.cafeorden.desktop.ui;

import com.cafeorden.desktop.model.Rol;
import com.cafeorden.desktop.model.Usuario;
import com.cafeorden.desktop.service.CafeOrdenApiClient;
import com.cafeorden.desktop.service.SessionService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Panel para crear, aprobar, desactivar, cambiar de rol y eliminar cuentas (RF-18 de la ERS).
 */
class UsuariosPanel extends JPanel {
    private static final String[] COLUMNAS = {"ID", "Usuario", "Rol", "Estado"};

    private final CafeOrdenApiClient apiClient;
    private final SessionService sessionService;
    private final Consumer<String> statusUpdater;
    private final String usuarioActual;
    private final JButton btnEstado = Boton.secundario("Aprobar");
    private final JButton btnRol = Boton.secundario("Cambiar rol");
    private final JButton btnEliminar = Boton.secundario("Eliminar");
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNAS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private List<Usuario> usuarios = List.of();

    UsuariosPanel(
            CafeOrdenApiClient apiClient,
            SessionService sessionService,
            String usuarioActual,
            Consumer<String> statusUpdater) {
        this.apiClient = apiClient;
        this.sessionService = sessionService;
        this.usuarioActual = usuarioActual;
        this.statusUpdater = statusUpdater;
        setLayout(new BorderLayout());

        JButton btnRefrescar = Boton.secundario("↻ Refrescar");
        btnRefrescar.addActionListener(e -> refrescar());
        JButton btnCrear = Boton.principal("Crear usuario");
        btnCrear.addActionListener(e -> crear());
        btnEstado.addActionListener(e -> cambiarEstado(seleccionado()));
        btnRol.addActionListener(e -> cambiarRol(seleccionado()));
        btnEliminar.addActionListener(e -> eliminar(seleccionado()));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 12));
        toolbar.add(btnRefrescar);
        toolbar.add(btnCrear);
        toolbar.add(btnEstado);
        toolbar.add(btnRol);
        toolbar.add(btnEliminar);
        add(toolbar, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> actualizarBotones());
        add(Estilo.tabla(table), BorderLayout.CENTER);
        actualizarBotones();
    }

    void refrescar() {
        refrescar(null);
    }

    private void refrescar(String nuevo) {
        Tarea.ejecutar(apiClient::listarUsuarios, cuentas -> mostrar(cuentas, nuevo),
                ex -> statusUpdater.accept("Error al cargar usuarios: " + MensajesError.extraer(ex)));
    }

    /** Muestra las cuentas y selecciona la recién creada o, si no hay, la que ya estaba elegida. */
    void mostrar(List<Usuario> cuentas, String nuevo) {
        Usuario anterior = seleccionado();
        String elegido = nuevo != null || anterior == null ? nuevo : anterior.nombre();
        usuarios = cuentas;
        tableModel.setRowCount(0);
        for (Usuario cuenta : cuentas) {
            tableModel.addRow(new Object[] {
                cuenta.id(), cuenta.nombre(), cuenta.rol(), cuenta.activo() ? "Activo" : "Sin acceso"});
        }
        for (int fila = 0; fila < cuentas.size(); fila++) {
            if (cuentas.get(fila).nombre().equals(elegido)) {
                table.setRowSelectionInterval(fila, fila);
                table.scrollRectToVisible(table.getCellRect(fila, 0, true));
            }
        }
        actualizarBotones();
        long pendientes = cuentas.stream().filter(cuenta -> !cuenta.activo()).count();
        statusUpdater.accept(cuentas.size() + " usuarios, " + pendientes + " sin acceso");
    }

    private Usuario seleccionado() {
        int fila = table.getSelectedRow();
        return fila < 0 || fila >= usuarios.size() ? null : usuarios.get(fila);
    }

    private void actualizarBotones() {
        Usuario cuenta = seleccionado();
        boolean editable = cuenta != null && !cuenta.nombre().equals(usuarioActual);
        btnEstado.setEnabled(editable);
        btnRol.setEnabled(editable);
        btnEliminar.setEnabled(editable);
        btnEstado.setText(cuenta != null && cuenta.activo() ? "Quitar acceso" : "Aprobar");
        btnRol.setText(cuenta == null ? "Cambiar rol" : "Cambiar a " + otroRol(cuenta));
    }

    private static Rol otroRol(Usuario cuenta) {
        return cuenta.rol() == Rol.ADMINISTRADOR ? Rol.OPERATIVO : Rol.ADMINISTRADOR;
    }

    private void crear() {
        String nombre = RegistroDialog.conRol(sessionService)
                .mostrar(SwingUtilities.getWindowAncestor(this));
        if (nombre != null) {
            refrescar(nombre);
        }
    }

    private void cambiarEstado(Usuario cuenta) {
        guardar(() -> apiClient.actualizarUsuario(cuenta.id(), cuenta.rol(), !cuenta.activo()));
    }

    private void cambiarRol(Usuario cuenta) {
        String pregunta = "¿Cambiar a '" + cuenta.nombre() + "' al rol " + otroRol(cuenta) + "?";
        if (MensajesError.confirmar(this, pregunta, "Cambiar rol")) {
            guardar(() -> apiClient.actualizarUsuario(cuenta.id(), otroRol(cuenta), cuenta.activo()));
        }
    }

    private void eliminar(Usuario cuenta) {
        String pregunta = "¿Eliminar la cuenta '" + cuenta.nombre() + "'? No se puede deshacer.";
        if (MensajesError.confirmar(this, pregunta, "Eliminar")) {
            guardar(() -> {
                apiClient.eliminarUsuario(cuenta.id());
                return null;
            });
        }
    }

    private void guardar(Callable<Usuario> cambio) {
        Tarea.ejecutar(cambio, resultado -> refrescar(), ex -> {
            MensajesError.mostrar(this, ex, "No se pudo cambiar el usuario");
            refrescar();
        });
    }
}
