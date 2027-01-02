package com.cafeorden.desktop;

import com.cafeorden.desktop.ui.Estilo;
import com.cafeorden.desktop.ui.LoginWindow;
import javax.swing.SwingUtilities;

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
        if (!apiUrl.contains("://")) {
            apiUrl = "http://" + apiUrl;
        }

        final String targetUrl = apiUrl;
        SwingUtilities.invokeLater(() -> {
            Estilo.instalar();
            new LoginWindow(targetUrl).setVisible(true);
        });
    }
}
