package com.cafeorden.desktop.ui;

import com.cafeorden.desktop.service.CafeOrdenApiClient;
import java.awt.BorderLayout;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.Timer;

/**
 * Ventana principal de la consola operativa de CaféOrden con polling automático cada 6 segundos.
 */
public class MainWindow extends JFrame {
    private static final int POLLING_MS = 6000;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JLabel statusLabel;
    private final PedidosPanel pedidosPanel;
    private final ProductosPanel productosPanel;
    private final Timer pollingTimer;

    public MainWindow(String apiBaseUrl) {
        super("CaféOrden — Consola Operativa de Cafetería");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(980, 620);
        setLocationRelativeTo(null);

        CafeOrdenApiClient apiClient = new CafeOrdenApiClient(apiBaseUrl);
        statusLabel = new JLabel("Iniciando conexión con " + apiBaseUrl + "...");

        pedidosPanel = new PedidosPanel(apiClient, this::actualizarEstadoBarra);
        productosPanel = new ProductosPanel(apiClient, this::actualizarEstadoBarra);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Cola de Pedidos (RF-04)", pedidosPanel);
        tabs.addTab("Control de Disponibilidad (RF-02)", productosPanel);

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        root.add(tabs, BorderLayout.CENTER);

        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBorder(BorderFactory.createEmptyBorder(4, 6, 2, 6));
        statusBar.add(statusLabel, BorderLayout.WEST);
        statusBar.add(new JLabel("Polling automático: 6s | API: " + apiBaseUrl), BorderLayout.EAST);
        root.add(statusBar, BorderLayout.SOUTH);

        setContentPane(root);

        pedidosPanel.refrescarAsync(false);
        productosPanel.refrescarAsync(true);

        pollingTimer = new Timer(POLLING_MS, e -> pedidosPanel.refrescarAsync(true));
        pollingTimer.start();
    }

    private void actualizarEstadoBarra(String mensaje) {
        String hora = LocalTime.now().format(TIME_FORMATTER);
        statusLabel.setText("[" + hora + "] " + mensaje);
    }

    @Override
    public void dispose() {
        pollingTimer.stop();
        super.dispose();
    }
}
