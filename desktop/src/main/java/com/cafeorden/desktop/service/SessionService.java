package com.cafeorden.desktop.service;

import com.cafeorden.desktop.model.Rol;
import com.cafeorden.desktop.model.Sesion;
import com.cafeorden.desktop.model.Usuario;
import java.net.URI;
import java.util.Set;

/**
 * Inicia y cierra la sesión del personal (RF-18 de la ERS).
 */
public class SessionService {
    private static final Set<String> HOSTS_LOCALES = Set.of("localhost", "127.0.0.1", "[::1]");

    private final CafeOrdenApiClient apiClient;

    public SessionService(CafeOrdenApiClient apiClient) {
        this.apiClient = apiClient;
    }

    /**
     * Valida los campos e inicia sesión; las siguientes solicitudes llevan el token recibido.
     *
     * @param usuario nombre de usuario
     * @param clave clave escrita; no se guarda
     * @return sesión abierta
     * @throws ApiException si las credenciales no son válidas o no hay conexión
     * @throws IllegalArgumentException si falta algún campo
     */
    public Sesion iniciarSesion(String usuario, String clave) throws ApiException {
        if (usuario.isBlank() || clave.isEmpty()) {
            throw new IllegalArgumentException("Escribe tu usuario y tu clave.");
        }
        Sesion sesion = apiClient.iniciarSesion(usuario.strip(), clave);
        apiClient.usarToken(sesion.token());
        return sesion;
    }

    /**
     * Solicita una cuenta nueva; no abre sesión porque un administrador debe aprobarla.
     *
     * @param usuario nombre de usuario
     * @param clave clave elegida; no se guarda
     * @param repeticion clave escrita por segunda vez
     * @throws ApiException si el nombre ya existe o no hay conexión
     * @throws IllegalArgumentException si algún dato no es válido
     */
    public void registrar(String usuario, String clave, String repeticion) throws ApiException {
        CredencialesValidator.validar(usuario, clave, repeticion);
        apiClient.registrarUsuario(usuario.strip(), clave);
    }

    /**
     * Crea una cuenta activa con el rol indicado; la API exige una sesión de administrador.
     *
     * @param usuario nombre de usuario nuevo
     * @param clave clave inicial; nunca se guarda ni se registra
     * @param repeticion la misma clave escrita otra vez
     * @param rol permisos de la cuenta
     * @return cuenta creada
     * @throws ApiException si el nombre ya existe, falta permiso o no hay conexión
     * @throws IllegalArgumentException si algún dato no es válido
     */
    public Usuario crearUsuario(String usuario, String clave, String repeticion, Rol rol)
            throws ApiException {
        CredencialesValidator.validar(usuario, clave, repeticion);
        return apiClient.crearUsuario(usuario.strip(), clave, rol);
    }

    /**
     * Olvida el token y pide a la API que lo invalide. Sin conexión, el token vence solo.
     */
    public void cerrarSesion() {
        try {
            apiClient.cerrarSesion();
        } catch (ApiException ignored) {
            // El usuario ya salió del escritorio; la API descarta el token cuando vence.
        } finally {
            apiClient.usarToken(null);
        }
    }

    /**
     * Indica si la clave viajaría sin cifrar por la red.
     *
     * @param apiUrl dirección de la API
     * @return true si usa HTTP hacia otro equipo
     */
    public static boolean conexionSinCifrar(String apiUrl) {
        URI uri = URI.create(apiUrl);
        return !"https".equalsIgnoreCase(uri.getScheme())
                && !HOSTS_LOCALES.contains(String.valueOf(uri.getHost()));
    }
}
