package com.cafeorden.desktop.service;

import com.cafeorden.desktop.model.ApiErrorResponse;
import com.cafeorden.desktop.model.EstadoPedido;
import com.cafeorden.desktop.model.Pedido;
import com.cafeorden.desktop.model.Producto;
import com.cafeorden.desktop.model.ProductoNuevo;
import com.cafeorden.desktop.model.Rol;
import com.cafeorden.desktop.model.Sesion;
import com.cafeorden.desktop.model.Usuario;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Cliente HTTP nativo (Java 17 HttpClient + Gson) para consumir los endpoints de CaféOrden.
 */
public class CafeOrdenApiClient {
    private static final Duration TIMEOUT = Duration.ofSeconds(8);
    private static final Type PRODUCTO_LIST_TYPE = new TypeToken<List<Producto>>() { }.getType();
    private static final Type USUARIO_LIST_TYPE = new TypeToken<List<Usuario>>() { }.getType();
    private static final Type PEDIDO_LIST_TYPE = new TypeToken<List<Pedido>>() { }.getType();

    private final String baseUrl;
    private final HttpClient httpClient;
    private final Gson gson;
    private final EstadoPedidoService estadoService;
    private volatile String token;
    private volatile Runnable alVencerSesion = () -> { };

    public CafeOrdenApiClient(String baseUrl) {
        this(
                baseUrl,
                crearHttpClient(),
                new Gson(),
                new EstadoPedidoService()
        );
    }

    public CafeOrdenApiClient(
            String baseUrl,
            HttpClient httpClient,
            Gson gson,
            EstadoPedidoService estadoService) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = httpClient;
        this.gson = gson;
        this.estadoService = estadoService;
    }

    /**
     * Fija HTTP/1.1: por defecto Java pide pasar a HTTP/2 y Uvicorn rechaza con 400 las
     * solicitudes que llevan cuerpo (POST y PATCH).
     */
    private static HttpClient crearHttpClient() {
        return HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(TIMEOUT)
                .build();
    }

    void usarToken(String nuevoToken) {
        token = nuevoToken;
    }

    /**
     * Define qué hacer cuando la API deja de aceptar el token de la sesión.
     *
     * @param accion se ejecuta en el hilo de la solicitud, no en el de la interfaz
     */
    public void alVencerSesion(Runnable accion) {
        alVencerSesion = accion;
    }

    Sesion iniciarSesion(String usuario, String clave) throws ApiException {
        HttpRequest request = nuevaSolicitud("/api/v1/auth/login")
                .POST(HttpRequest.BodyPublishers.ofString(
                        gson.toJson(Map.of("usuario", usuario, "clave", clave))))
                .build();
        return gson.fromJson(execute(request).body(), Sesion.class);
    }

    void registrarUsuario(String usuario, String clave) throws ApiException {
        execute(nuevaSolicitud("/api/v1/auth/registro")
                .POST(HttpRequest.BodyPublishers.ofString(
                        gson.toJson(Map.of("usuario", usuario, "clave", clave))))
                .build());
    }

    Usuario crearUsuario(String usuario, String clave, Rol rol) throws ApiException {
        HttpRequest request = nuevaSolicitud("/api/v1/usuarios")
                .POST(HttpRequest.BodyPublishers.ofString(
                        gson.toJson(Map.of("usuario", usuario, "clave", clave, "rol", rol))))
                .build();
        return gson.fromJson(execute(request).body(), Usuario.class);
    }

    void cerrarSesion() throws ApiException {
        execute(nuevaSolicitud("/api/v1/auth/logout")
                .POST(HttpRequest.BodyPublishers.noBody())
                .build());
    }

    private HttpRequest.Builder nuevaSolicitud(String ruta) {
        HttpRequest.Builder solicitud = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + ruta))
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json");
        String actual = token;
        return actual == null ? solicitud : solicitud.header("Authorization", "Bearer " + actual);
    }

    /**
     * Lista todos los productos, también los desactivados; exige rol administrador.
     *
     * @return lista de productos
     * @throws ApiException ante error HTTP o de red
     */
    public List<Producto> listarProductos() throws ApiException {
        HttpRequest request = nuevaSolicitud("/api/v1/productos?incluir_inactivos=true")
                .GET()
                .build();

        HttpResponse<String> response = execute(request);
        return gson.fromJson(response.body(), PRODUCTO_LIST_TYPE);
    }

    /**
     * Registra un producto en el catálogo (RF-05 de la ERS).
     *
     * @param producto datos ya validados
     * @return producto creado, con el id asignado por el servidor
     * @throws ApiException ante nombre duplicado, error HTTP o de red
     */
    public Producto crearProducto(ProductoNuevo producto) throws ApiException {
        HttpRequest request = nuevaSolicitud("/api/v1/productos")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(producto)))
                .build();

        HttpResponse<String> response = execute(request);
        return gson.fromJson(response.body(), Producto.class);
    }

    /**
     * Cambia nombre, descripción, categoría y precio de un producto (RF-06 de la ERS).
     *
     * @param productoId identificador del producto
     * @param datos datos ya validados, sin disponibilidad
     * @return producto actualizado
     * @throws ApiException ante nombre duplicado, error HTTP o de red
     */
    public Producto editarProducto(int productoId, ProductoNuevo datos) throws ApiException {
        HttpRequest request = nuevaSolicitud("/api/v1/productos/" + productoId)
                .PUT(HttpRequest.BodyPublishers.ofString(gson.toJson(datos)))
                .build();
        return gson.fromJson(execute(request).body(), Producto.class);
    }

    /**
     * Elimina un producto que no aparezca en ningún pedido.
     *
     * @param productoId identificador del producto
     * @throws ApiException si tiene pedidos, ya no existe o hay un error HTTP o de red
     */
    public void eliminarProducto(int productoId) throws ApiException {
        execute(nuevaSolicitud("/api/v1/productos/" + productoId).DELETE().build());
    }

    /**
     * Lista las cuentas de usuario; exige rol administrador.
     *
     * @return cuentas, primero las que esperan aprobación
     * @throws ApiException ante error HTTP o de red
     */
    public List<Usuario> listarUsuarios() throws ApiException {
        HttpRequest request = nuevaSolicitud("/api/v1/usuarios").GET().build();
        return gson.fromJson(execute(request).body(), USUARIO_LIST_TYPE);
    }

    /**
     * Cambia el rol y el estado de otra cuenta; la API cierra sus sesiones.
     *
     * @param usuarioId identificador de la cuenta
     * @param rol rol asignado
     * @param activo si la cuenta puede entrar
     * @return cuenta actualizada
     * @throws ApiException ante error HTTP o de red
     */
    public Usuario actualizarUsuario(int usuarioId, Rol rol, boolean activo) throws ApiException {
        String body = gson.toJson(Map.of("rol", rol, "activo", activo));
        HttpRequest request = nuevaSolicitud("/api/v1/usuarios/" + usuarioId)
                .method("PATCH", HttpRequest.BodyPublishers.ofString(body))
                .build();
        return gson.fromJson(execute(request).body(), Usuario.class);
    }

    /**
     * Elimina otra cuenta y sus sesiones.
     *
     * @param usuarioId identificador de la cuenta
     * @throws ApiException ante error HTTP o de red
     */
    public void eliminarUsuario(int usuarioId) throws ApiException {
        execute(nuevaSolicitud("/api/v1/usuarios/" + usuarioId).DELETE().build());
    }

    /**
     * Retira un producto del catálogo o lo devuelve, sin perder su historial (RF-07 de la ERS).
     *
     * @param productoId identificador del producto
     * @param activo false para desactivarlo
     * @return producto actualizado
     * @throws ApiException ante error HTTP o de red
     */
    public Producto cambiarActivo(int productoId, boolean activo) throws ApiException {
        HttpRequest request = nuevaSolicitud("/api/v1/productos/" + productoId + "/activo")
                .method("PATCH", HttpRequest.BodyPublishers.ofString(gson.toJson(Map.of("activo", activo))))
                .build();
        return gson.fromJson(execute(request).body(), Producto.class);
    }

    /**
     * Actualiza la disponibilidad de un producto (RF-02).
     *
     * @param productoId identificador del producto
     * @param disponible nuevo estado booleano
     * @return producto actualizado
     * @throws ApiException ante error HTTP o de red
     */
    public Producto actualizarDisponibilidad(int productoId, boolean disponible) throws ApiException {
        String body = gson.toJson(Map.of("disponible", disponible));
        HttpRequest request = nuevaSolicitud("/api/v1/productos/" + productoId + "/disponibilidad")
                .method("PATCH", HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = execute(request);
        return gson.fromJson(response.body(), Producto.class);
    }

    /**
     * Consulta pedidos con filtro opcional por estado (RF-05).
     *
     * @param estadoFiltro estado opcional para filtrar o null para todos
     * @return lista de pedidos
     * @throws ApiException ante error HTTP o de red
     */
    public List<Pedido> listarPedidos(EstadoPedido estadoFiltro) throws ApiException {
        String path = "/api/v1/pedidos";
        if (estadoFiltro != null) {
            String encoded = URLEncoder.encode(estadoFiltro.name(), StandardCharsets.UTF_8);
            path += "?estado=" + encoded;
        }
        HttpRequest request = nuevaSolicitud(path)
                .GET()
                .build();

        HttpResponse<String> response = execute(request);
        return gson.fromJson(response.body(), PEDIDO_LIST_TYPE);
    }

    /**
     * Avanza el estado de un pedido validando localmente RF-04 antes de invocar la API.
     *
     * @param pedidoId identificador del pedido
     * @param estadoActual estado actual conocido
     * @param nuevoEstado estado destino secuencial
     * @return pedido actualizado
     * @throws ApiException ante transición inválida, error HTTP o fallo de red
     */
    public Pedido actualizarEstadoPedido(
            int pedidoId,
            EstadoPedido estadoActual,
            EstadoPedido nuevoEstado) throws ApiException {
        try {
            estadoService.validarTransicion(estadoActual, nuevoEstado);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            throw new ApiException(400, "TRANSICION_ESTADO_INVALIDA", ex.getMessage(), ex);
        }

        String body = gson.toJson(Map.of("estado", nuevoEstado.name()));
        HttpRequest request = nuevaSolicitud("/api/v1/pedidos/" + pedidoId + "/estado")
                .method("PATCH", HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = execute(request);
        return gson.fromJson(response.body(), Pedido.class);
    }

    private HttpResponse<String> execute(HttpRequest request) throws ApiException {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            if (status >= 200 && status < 300) {
                return response;
            }
            if (status == 401 && token != null) {
                token = null;
                alVencerSesion.run();
            }
            throw parseError(status, response.body());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "INTERRUPTED", "La solicitud fue interrumpida.", ex);
        } catch (IOException ex) {
            throw new ApiException(
                    0,
                    "NETWORK_ERROR",
                    "No se pudo conectar con el backend (" + baseUrl
                            + "). Verifica que el servidor esté en ejecución.",
                    ex);
        }
    }

    private ApiException parseError(int status, String body) {
        if (body != null && !body.isBlank()) {
            try {
                ApiErrorResponse parsed = gson.fromJson(body, ApiErrorResponse.class);
                if (parsed != null && parsed.getMessage() != null && !parsed.getMessage().isBlank()) {
                    String detailsText = parsed.getDetails().stream()
                            .map(ApiErrorResponse.ErrorDetail::getReason)
                            .collect(Collectors.joining("; "));
                    String fullMessage = detailsText.isBlank()
                            ? parsed.getMessage()
                            : parsed.getMessage() + " (" + detailsText + ")";
                    String code = parsed.getCode() != null ? parsed.getCode() : "HTTP_" + status;
                    return new ApiException(status, code, fullMessage);
                }
            } catch (JsonSyntaxException ignored) {
                // Respuesta no JSON; usar mensaje genérico controlado
            }
        }
        return new ApiException(
                status,
                "HTTP_" + status,
                "El servidor respondió con error HTTP " + status + ".");
    }
}
