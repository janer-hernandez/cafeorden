package com.cafeorden.desktop.ui;

import com.cafeorden.desktop.model.Sesion;
import com.cafeorden.desktop.service.CafeOrdenApiClient;
import com.cafeorden.desktop.service.SessionService;
import java.awt.BorderLayout;
import java.util.prefs.Preferences;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

/**
 * Ventana de inicio de sesión del personal (RF-18 de la ERS).
 */
public class LoginWindow extends JFrame {
    private static final String USUARIO_RECORDADO = "usuario";

    private final String apiUrl;
    private final CafeOrdenApiClient apiClient;
    private final SessionService sessionService;
    private final Preferences preferencias = Preferences.userNodeForPackage(LoginWindow.class);
    private final JTextField usuario = new JTextField(24);
    private final JPasswordField clave = new JPasswordField(24);
    private final JCheckBox recordar = Estilo.casilla("Recordar mi usuario", false);
    private final JButton btnEntrar = Boton.principal("Ingresar");
    private final JLabel mensaje = Estilo.mensajeError();

    public LoginWindow(String apiUrl) {
        super("CaféOrden — Iniciar sesión");
        this.apiUrl = apiUrl;
        apiClient = new CafeOrdenApiClient(apiUrl);
        sessionService = new SessionService(apiClient);
        setIconImage(Estilo.logotipo());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel formulario = Estilo.columna();
        Estilo.agregar(formulario, new Campo(usuario, Icono.USUARIO, "Nombre de usuario"), 16);
        Estilo.agregar(formulario, new Campo(clave, Icono.CANDADO, "Contraseña"), 14);
        Estilo.agregar(formulario, recordar, 14);
        Estilo.agregar(formulario, mensaje, 10);
        Estilo.agregar(formulario, btnEntrar, 10);
        JButton btnCrear = Boton.secundario("Crear usuario");
        btnCrear.addActionListener(e -> crearUsuario());
        Estilo.agregar(formulario, btnCrear, 10);
        if (SessionService.conexionSinCifrar(apiUrl)) {
            Estilo.agregar(formulario, new JLabel("Conexión sin cifrar: usa HTTPS fuera de pruebas."), 14);
        }
        usuario.getAccessibleContext().setAccessibleName("Nombre de usuario");
        clave.getAccessibleContext().setAccessibleName("Contraseña");
        usuario.setText(preferencias.get(USUARIO_RECORDADO, ""));
        recordar.setSelected(!usuario.getText().isEmpty());

        JPanel contenido = new JPanel(new BorderLayout());
        contenido.add(Estilo.encabezado("Iniciar sesión"), BorderLayout.NORTH);
        contenido.add(formulario, BorderLayout.CENTER);

        btnEntrar.addActionListener(e -> entrar());
        getRootPane().setDefaultButton(btnEntrar);
        setContentPane(contenido);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
        if (recordar.isSelected()) {
            clave.requestFocusInWindow();
        }
    }

    private void crearUsuario() {
        String nombre = new RegistroDialog(sessionService).mostrar(this);
        if (nombre != null) {
            usuario.setText(nombre);
            mostrarMensaje("Cuenta creada. Un administrador debe aprobarla.");
            mensaje.setForeground(Estilo.EXITO);
        }
    }

    void mostrarMensaje(String texto) {
        mensaje.setForeground(Estilo.ERROR);
        mensaje.setText(texto);
        pack();
    }

    /** Guarda solo el nombre de usuario; la contraseña nunca se almacena. */
    private void recordarUsuario(String nombre) {
        if (recordar.isSelected()) {
            preferencias.put(USUARIO_RECORDADO, nombre);
        } else {
            preferencias.remove(USUARIO_RECORDADO);
        }
    }

    private void entrar() {
        String nombre = usuario.getText();
        String secreto = new String(clave.getPassword());
        clave.setText("");
        btnEntrar.setEnabled(false);
        btnEntrar.setText("Solicitando token…");
        mostrarMensaje(" ");

        new SwingWorker<Sesion, Void>() {
            @Override
            protected Sesion doInBackground() throws Exception {
                return sessionService.iniciarSesion(nombre, secreto);
            }

            @Override
            protected void done() {
                btnEntrar.setEnabled(true);
                btnEntrar.setText("Ingresar");
                try {
                    Sesion sesion = get();
                    recordarUsuario(sesion.usuario());
                    new MainWindow(apiUrl, apiClient, sessionService, sesion).setVisible(true);
                    dispose();
                } catch (Exception ex) {
                    mostrarMensaje(MensajesError.extraer(ex));
                    clave.requestFocusInWindow();
                }
            }
        }.execute();
    }
}
