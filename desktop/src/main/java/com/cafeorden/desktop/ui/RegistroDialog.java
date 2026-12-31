package com.cafeorden.desktop.ui;

import com.cafeorden.desktop.model.Rol;
import com.cafeorden.desktop.service.SessionService;
import java.util.concurrent.Callable;
import javax.swing.JComboBox;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/**
 * Formulario para crear una cuenta; devuelve el nombre registrado. Desde el inicio de sesión la
 * cuenta queda por aprobar; el administrador elige el rol y la cuenta queda activa.
 */
class RegistroDialog extends FormularioDialog<String> {
    private final JTextField usuario = new JTextField(26);
    private final JPasswordField clave = new JPasswordField(26);
    private final JPasswordField repeticion = new JPasswordField(26);
    private final SessionService sessionService;
    private final JComboBox<Rol> rol;

    /** Solicitud desde el inicio de sesión, sin elegir rol. */
    RegistroDialog(SessionService sessionService) {
        this(sessionService, null);
    }

    private RegistroDialog(SessionService sessionService, JComboBox<Rol> rol) {
        super("Crear usuario", "Crear cuenta");
        this.sessionService = sessionService;
        this.rol = rol;
        Estilo.agregarCampo(formulario, "Usuario", usuario,
                new Campo(usuario, Icono.USUARIO, "Ej. ana.gomez"));
        Estilo.agregarCampo(formulario, "Contraseña", clave,
                new Campo(clave, Icono.CANDADO, "Mínimo 10 caracteres"));
        Estilo.agregarCampo(formulario, "Repite la contraseña", repeticion,
                new Campo(repeticion, Icono.CANDADO, "La misma contraseña"));
        if (rol != null) {
            Estilo.lista(rol);
            Estilo.agregarCampo(formulario, "Rol", rol, rol);
        }
    }

    /** Formulario para el administrador; propone el rol con menos permisos. */
    static RegistroDialog conRol(SessionService sessionService) {
        JComboBox<Rol> roles = new JComboBox<>(Rol.values());
        roles.setSelectedItem(Rol.OPERATIVO);
        return new RegistroDialog(sessionService, roles);
    }

    @Override
    protected Callable<String> prepararEnvio() {
        String nombre = usuario.getText();
        String secreto = new String(clave.getPassword());
        String repetido = new String(repeticion.getPassword());
        if (rol != null) {
            Rol elegido = (Rol) rol.getSelectedItem();
            return () -> sessionService.crearUsuario(nombre, secreto, repetido, elegido).nombre();
        }
        return () -> {
            sessionService.registrar(nombre, secreto, repetido);
            return nombre.strip();
        };
    }
}
