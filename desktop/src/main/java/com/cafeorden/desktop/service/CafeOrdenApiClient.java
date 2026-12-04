package com.cafeorden.desktop.service;

import com.cafeorden.desktop.model.ApiErrorResponse;
import com.cafeorden.desktop.model.EstadoPedido;
import com.cafeorden.desktop.model.Pedido;
import com.cafeorden.desktop.model.Producto;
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
    private static final Type PEDIDO_LIST_TYPE = new TypeToken<List<Pedido>>() { }.getType();

    private final String baseUrl;
    private final HttpClient httpClient;
    private final Gson gson;
    private final EstadoPedidoService estadoService;

    public CafeOrdenApiClient(String baseUrl) {
        this(
                baseUrl,
                HttpClient.newBuilder().connectTimeout(TIMEOUT).build(),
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
     * Lista todos los productos del catálogo (RF-01).
     *
     * @return lista de productos
     * @throws ApiException ante error HTTP o de red
     */
    public List<Producto> listarProductos() throws ApiException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/v1/productos"))
                .timeout(TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = execute(request);
        return gson.fromJson(response.body(), PRODUCTO_LIST_TYPE);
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
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/v1/productos/" + productoId + "/disponibilidad"))
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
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
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(TIMEOUT)
                .header("Accept", "application/json")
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
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/v1/pedidos/" + pedidoId + "/estado"))
                .timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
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
