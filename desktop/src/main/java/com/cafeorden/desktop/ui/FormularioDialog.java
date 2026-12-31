package com.cafeorden.desktop.ui;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.concurrent.Callable;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;

/**
 * Diálogo que valida, envía a la API y solo se cierra si todo salió bien; así no se pierde lo escrito.
 *
 * @param <T> resultado de la operación
 */
abstract class FormularioDialog<T> {
    protected final JPanel formulario = Estilo.columna();
    private final String titulo;
    private final String textoAceptar;
    private final JTextArea mensaje = new JTextArea(2, 1);
    private JDialog dialogo;
    private JButton aceptar;
    private JButton cancelar;
    private T resultado;

    FormularioDialog(String titulo, String textoAceptar) {
        this.titulo = titulo;
        this.textoAceptar = textoAceptar;
        mensaje.setFont(Estilo.fuente(Font.PLAIN, 14));
        mensaje.setForeground(Estilo.ERROR);
        mensaje.setLineWrap(true);
        mensaje.setWrapStyleWord(true);
        mensaje.setEditable(false);
        mensaje.setFocusable(false);
    }

    /**
     * Lee y valida los campos en el hilo de la interfaz.
     *
     * @return operación de red lista para ejecutarse en segundo plano
     * @throws IllegalArgumentException con un mensaje legible si algún campo no es válido
     */
    protected abstract Callable<T> prepararEnvio();

    /** Muestra el formulario y devuelve el resultado, o null si se cancela. */
    T mostrar(Window padre) {
        dialogo = new JDialog(padre, "CaféOrden", Dialog.ModalityType.APPLICATION_MODAL);
        dialogo.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialogo.setContentPane(crearContenido());
        dialogo.pack();
        dialogo.setResizable(false);
        dialogo.setLocationRelativeTo(padre);
        dialogo.setVisible(true);
        return resultado;
    }

    private JPanel crearContenido() {
        aceptar = Boton.principal(textoAceptar);
        aceptar.addActionListener(e -> enviar());
        cancelar = Boton.secundario("Cancelar");
        cancelar.addActionListener(e -> dialogo.dispose());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botones.add(cancelar);
        botones.add(aceptar);
        Estilo.agregar(formulario, mensaje, 8);
        Estilo.agregar(formulario, botones, 10);

        dialogo.getRootPane().setDefaultButton(aceptar);
        dialogo.getRootPane().registerKeyboardAction(
                e -> cancelar.doClick(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        JPanel contenido = new JPanel(new BorderLayout());
        contenido.add(Estilo.encabezado(titulo), BorderLayout.NORTH);
        contenido.add(formulario, BorderLayout.CENTER);
        return contenido;
    }

    private void enviar() {
        Callable<T> operacion;
        try {
            operacion = prepararEnvio();
        } catch (IllegalArgumentException ex) {
            mensaje.setText(ex.getMessage());
            return;
        }
        ocupar(true);
        mensaje.setText("");
        Tarea.ejecutar(
                operacion,
                valor -> {
                    resultado = valor;
                    dialogo.dispose();
                },
                ex -> {
                    ocupar(false);
                    mensaje.setText(MensajesError.extraer(ex));
                });
    }

    /** Mientras se envía no se puede cerrar: la API podría guardar sin que la tabla se entere. */
    private void ocupar(boolean ocupado) {
        aceptar.setEnabled(!ocupado);
        cancelar.setEnabled(!ocupado);
        dialogo.setDefaultCloseOperation(
                ocupado ? JDialog.DO_NOTHING_ON_CLOSE : JDialog.DISPOSE_ON_CLOSE);
    }
}
