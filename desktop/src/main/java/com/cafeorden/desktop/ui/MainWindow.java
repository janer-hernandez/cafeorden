package com.cafeorden.desktop.ui;

import com.cafeorden.desktop.model.Rol;
import com.cafeorden.desktop.model.Sesion;
import com.cafeorden.desktop.service.CafeOrdenApiClient;
import com.cafeorden.desktop.service.PermissionPolicy;
import com.cafeorden.desktop.service.SessionService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Ventana principal de la consola operativa de CaféOrden con polling automático cada 6 segundos.
 */
public class MainWindow extends JFrame {
    private static final int POLLING_MS = 6000;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final String apiUrl;
    private final CafeOrdenApiClient apiClient;
    private final SessionService sessionService;
    private final JLabel statusLabel;
    private final JTabbedPane tabs = new JTabbedPane();
    private Timer pollingTimer;

    MainWindow(
            String apiUrl,
            CafeOrdenApiClient apiClient,
            SessionService sessionService,
            Sesion sesion) {
        super("CaféOrden — Consola Operativa de Cafetería");
        this.apiUrl = apiUrl;
        this.apiClient = apiClient;
        this.sessionService = sessionService;
        setIconImage(Estilo.logotipo());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(980, 680);
        setLocationRelativeTo(null);

        statusLabel = new JLabel("Iniciando conexión con " + apiUrl + "...");

        JPanel root = new JPanel(new BorderLayout(8, 8));
        tabs.setUI(new PestanasUI());
        tabs.setBorder(BorderFactory.createEmptyBorder(6, 16, 0, 16));
        root.add(crearBarraSesion(sesion), BorderLayout.NORTH);
        root.add(tabs, BorderLayout.CENTER);

        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBorder(BorderFactory.createEmptyBorder(2, 16, 12, 16));
        statusBar.add(statusLabel, BorderLayout.WEST);
        statusBar.add(new JLabel(textoToken(sesion) + "  ·  API: " + apiUrl), BorderLayout.EAST);
        root.add(statusBar, BorderLayout.SOUTH);

        setContentPane(root);
        configurarPestanas(sesion);
        apiClient.alVencerSesion(() -> SwingUtilities.invokeLater(
                () -> volverAlInicio("Tu sesión venció. Inicia sesión de nuevo.")));
    }

    /** Informa hasta cuándo sirve el token, sin mostrar su valor. */
    private static String textoToken(Sesion sesion) {
        LocalTime vence = LocalTime.now().plusSeconds(sesion.expiraEnSegundos());
        return "Token de sesión activo hasta las " + vence.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    private JPanel crearBarraSesion(Sesion sesion) {
        JButton btnSalir = Boton.secundario("Cerrar sesión");
        btnSalir.addActionListener(e -> {
            new Thread(sessionService::cerrarSesion, "cerrar-sesion").start();
            volverAlInicio(" ");
        });
        JLabel usuario = new JLabel(sesion.usuario() + " · " + sesion.rol());
        usuario.setForeground(Color.WHITE);
        JLabel marca = Estilo.titulo("CaféOrden");
        marca.setForeground(Color.WHITE);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        acciones.setOpaque(false);
        acciones.add(usuario);
        acciones.add(btnSalir);

        JPanel barra = new JPanel(new BorderLayout());
        barra.setBackground(Estilo.ESPRESSO);
        barra.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 8));
        barra.add(marca, BorderLayout.WEST);
        barra.add(acciones, BorderLayout.EAST);
        return barra;
    }

    private void configurarPestanas(Sesion sesion) {
        Rol rol = sesion.rol();
        if (PermissionPolicy.puedeGestionarPedidos(rol)) {
            PedidosPanel pedidos = new PedidosPanel(apiClient, this::actualizarEstadoBarra);
            tabs.addTab("Cola de Pedidos", pedidos);
            pedidos.refrescarAsync(false);
            pollingTimer = new Timer(POLLING_MS, e -> pedidos.refrescarAsync(true));
            pollingTimer.start();
        }
        if (PermissionPolicy.puedeGestionarProductos(rol)) {
            ProductosPanel productos = new ProductosPanel(apiClient, this::actualizarEstadoBarra);
            tabs.addTab("Productos", productos);
            productos.refrescarAsync(false);
        }
        if (PermissionPolicy.puedeGestionarUsuarios(rol)) {
            UsuariosPanel usuarios = new UsuariosPanel(
                    apiClient, sessionService, sesion.usuario(), this::actualizarEstadoBarra);
            tabs.addTab("Usuarios", usuarios);
            tabs.addChangeListener(e -> {
                if (tabs.getSelectedComponent() == usuarios) {
                    usuarios.refrescar();
                }
            });
        }
    }

    private void volverAlInicio(String mensaje) {
        LoginWindow login = new LoginWindow(apiUrl);
        login.mostrarMensaje(mensaje);
        login.setVisible(true);
        dispose();
    }

    private void actualizarEstadoBarra(String mensaje) {
        String hora = LocalTime.now().format(TIME_FORMATTER);
        statusLabel.setText("[" + hora + "] " + mensaje);
    }

    @Override
    public void dispose() {
        if (pollingTimer != null) {
            pollingTimer.stop();
        }
        super.dispose();
    }
}
