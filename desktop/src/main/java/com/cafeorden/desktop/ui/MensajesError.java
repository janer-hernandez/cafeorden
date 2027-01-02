package com.cafeorden.desktop.ui;

import java.awt.Component;
import javax.swing.JOptionPane;

/**
 * Traduce excepciones de tareas en segundo plano a mensajes para el usuario.
 */
final class MensajesError {
    private MensajesError() {
    }

    static String extraer(Exception ex) {
        Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
        return causa.getMessage() != null
                ? causa.getMessage()
                : "Error inesperado al comunicarse con la API.";
    }

    /** Pide confirmar una acción que no se puede deshacer; "Cancelar" es la opción inicial. */
    static boolean confirmar(Component padre, String pregunta, String accion) {
        Object[] opciones = {accion, "Cancelar"};
        int elegida = JOptionPane.showOptionDialog(
                padre, pregunta, accion, JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                null, opciones, opciones[1]);
        return elegida == 0;
    }

    /** Muestra el error, salvo que la ventana ya se haya cerrado, por ejemplo al vencer la sesión. */
    static void mostrar(Component padre, Exception ex, String titulo) {
        if (padre.isDisplayable()) {
            String mensaje = extraer(ex).replace(". ", ".\n");
            JOptionPane.showMessageDialog(padre, mensaje, titulo, JOptionPane.ERROR_MESSAGE);
        }
    }
}
