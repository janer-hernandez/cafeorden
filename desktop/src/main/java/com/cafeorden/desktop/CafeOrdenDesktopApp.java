package com.cafeorden.desktop;

import com.cafeorden.desktop.ui.MainWindow;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Punto de entrada de la consola operativa de escritorio de CaféOrden.
 */
public final class CafeOrdenDesktopApp {
    private static final String DEFAULT_API_URL = "http://localhost:8000";

    private CafeOrdenDesktopApp() {
    }

    public static void main(String[] args) {
        String apiUrl = System.getenv("CAFEORDEN_API_URL");
        if (args.length > 0 && !args[0].isBlank()) {
            apiUrl = args[0].trim();
        }
        if (apiUrl == null || apiUrl.isBlank()) {
            apiUrl = DEFAULT_API_URL;
        }

        final String targetUrl = apiUrl;
        SwingUtilities.invokeLater(() -> {
            configurarLookAndFeel();
            MainWindow window = new MainWindow(targetUrl);
            window.setVisible(true);
        });
    }

    private static void configurarLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    return;
                }
            }
        } catch (Exception ignored) {
            // Mantener LookAndFeel por defecto del sistema operativo
        }
    }
}
