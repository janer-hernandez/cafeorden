package com.cafeorden.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cafeorden.desktop.model.EstadoPedido;
import com.cafeorden.desktop.model.Pedido;
import com.cafeorden.desktop.model.Producto;
import com.cafeorden.desktop.model.ProductoNuevo;
import com.cafeorden.desktop.model.Rol;
import com.cafeorden.desktop.model.Usuario;
import com.cafeorden.desktop.service.ApiException;
import com.cafeorden.desktop.service.CafeOrdenApiClient;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias y de contrato HTTP para {@link CafeOrdenApiClient} (RF-02, RF-04, RNF-02).
 */
class CafeOrdenApiClientTest {
    private HttpServer server;
    private CafeOrdenApiClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        int port = server.getAddress().getPort();
        client = new CafeOrdenApiClient("http://127.0.0.1:" + port);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void debeListarProductosYActualizarDisponibilidad() throws Exception {
        server.createContext("/api/v1/productos", exchange -> {
            if ("GET".equals(exchange.getRequestMethod())) {
                String json = """
                        [{"id":1,"nombre":"Capuchino Clásico","categoria":"Bebidas Calientes",
                        "precio_unitario":8500.0,"disponible":true}]
                        """;
                sendJson(exchange, 200, json);
            } else {
                String json = """
                        {"id":1,"nombre":"Capuchino Clásico","categoria":"Bebidas Calientes",
                        "precio_unitario":8500.0,"disponible":false}
                        """;
                sendJson(exchange, 200, json);
            }
        });

        List<Producto> productos = client.listarProductos();
        assertEquals(1, productos.size());
        assertEquals("Capuchino Clásico", productos.get(0).getNombre());
        assertTrue(productos.get(0).isDisponible());

        Producto actualizado = client.actualizarDisponibilidad(1, false);
        assertFalse(actualizado.isDisponible());
    }

    @Test
    void debeRegistrarProductoConElContratoDeLaApi() throws Exception {
        AtomicReference<String> enviado = new AtomicReference<>();
        server.createContext("/api/v1/productos", exchange -> {
            enviado.set(exchange.getRequestMethod() + " "
                    + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            sendJson(exchange, 201, """
                    {"id":11,"nombre":"Pandebono","categoria":"Panadería",
                    "precio_unitario":4500.0,"disponible":true}
                    """);
        });

        Producto creado = client.crearProducto(
                new ProductoNuevo("Pandebono", "", "Panadería", new BigDecimal("4500"), true));

        assertEquals(11, creado.getId());
        assertEquals(
                "POST {\"nombre\":\"Pandebono\",\"descripcion\":\"\",\"categoria\":\"Panadería\","
                        + "\"precio_unitario\":4500,\"disponible\":true}",
                enviado.get());
    }

    @Test
    void debeEditarSinEnviarDisponibilidadYEliminarPorId() throws Exception {
        List<String> solicitudes = new CopyOnWriteArrayList<>();
        server.createContext("/api/v1/productos/7", exchange -> {
            String cuerpo = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            solicitudes.add(exchange.getRequestMethod() + " " + cuerpo);
            if ("DELETE".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
            } else {
                sendJson(exchange, 200, "{\"id\":7,\"nombre\":\"Croissant\"}");
            }
        });

        client.editarProducto(7, new ProductoNuevo("Croissant", "", "Panadería", new BigDecimal("6500"), null));
        client.eliminarProducto(7);
        client.cambiarActivo(7, false);

        assertEquals(List.of(
                "PUT {\"nombre\":\"Croissant\",\"descripcion\":\"\",\"categoria\":\"Panadería\","
                        + "\"precio_unitario\":6500}",
                "DELETE ",
                "PATCH {\"activo\":false}"), solicitudes);
    }

    @Test
    void debeInformarPorQueNoSePuedeEliminar() {
        server.createContext("/api/v1/productos/7", exchange -> sendJson(exchange, 400,
                "{\"code\":\"PRODUCTO_CON_PEDIDOS\",\"message\":\"Aparece en pedidos.\",\"details\":[]}"));

        ApiException ex = assertThrows(ApiException.class, () -> client.eliminarProducto(7));

        assertEquals("PRODUCTO_CON_PEDIDOS", ex.getErrorCode());
        assertEquals("Aparece en pedidos.", ex.getMessage());
    }

    @Test
    void debeListarYActualizarUsuarios() throws Exception {
        AtomicReference<String> enviado = new AtomicReference<>();
        String cuenta = "{\"id\":2,\"nombre\":\"ana\",\"rol\":\"OPERATIVO\",\"activo\":false}";
        server.createContext("/api/v1/usuarios", exchange -> {
            enviado.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            boolean lista = "GET".equals(exchange.getRequestMethod());
            sendJson(exchange, 200, lista ? "[" + cuenta + "]" : cuenta);
        });

        assertEquals(new Usuario(2, "ana", Rol.OPERATIVO, false), client.listarUsuarios().get(0));
        client.actualizarUsuario(2, Rol.ADMINISTRADOR, true);

        assertTrue(enviado.get().contains("\"rol\":\"ADMINISTRADOR\""));
        assertTrue(enviado.get().contains("\"activo\":true"));
    }

    @Test
    void noDebePedirCambioAHttp2PorqueUvicornRechazaElCuerpo() throws Exception {
        AtomicReference<String> upgrade = new AtomicReference<>();
        server.createContext("/api/v1/productos", exchange -> {
            upgrade.set(exchange.getRequestHeaders().getFirst("Upgrade"));
            sendJson(exchange, 200, "{\"id\":1,\"disponible\":true}");
        });

        client.actualizarDisponibilidad(1, true);

        assertNull(upgrade.get());
    }

    @Test
    void debeListarYAvanzarEstadoDePedido() throws Exception {
        server.createContext("/api/v1/pedidos", exchange -> {
            if ("GET".equals(exchange.getRequestMethod())) {
                String json = """
                        [{"id":10,"codigo":"ORD-0010","cliente_nombre":"Laura",
                        "estado":"PENDIENTE","total":8500.0,"items":[]}]
                        """;
                sendJson(exchange, 200, json);
            } else {
                String json = """
                        {"id":10,"codigo":"ORD-0010","cliente_nombre":"Laura",
                        "estado":"EN_PREPARACION","total":8500.0,"items":[]}
                        """;
                sendJson(exchange, 200, json);
            }
        });

        List<Pedido> pedidos = client.listarPedidos(EstadoPedido.PENDIENTE);
        assertEquals(1, pedidos.size());
        assertEquals("ORD-0010", pedidos.get(0).getCodigo());

        Pedido avanzado = client.actualizarEstadoPedido(
                10,
                EstadoPedido.PENDIENTE,
                EstadoPedido.EN_PREPARACION);
        assertEquals(EstadoPedido.EN_PREPARACION, avanzado.getEstado());
    }

    @Test
    void debeBloquearLocalmenteSaltoInvalidoSinLlamarAlServidor() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> client.actualizarEstadoPedido(10, EstadoPedido.PENDIENTE, EstadoPedido.LISTO));
        assertEquals(400, ex.getStatusCode());
        assertEquals("TRANSICION_ESTADO_INVALIDA", ex.getErrorCode());
    }

    @Test
    void debeParsearErrorResponseDeLaApiCorrectamente() {
        server.createContext("/api/v1/pedidos/99/estado", exchange -> {
            String errorJson = """
                    {"code":"PEDIDO_FINALIZADO",
                    "message":"No es posible modificar un pedido en estado ENTREGADO.",
                    "details":[{"field":"estado","reason":"Estado terminal"}]}
                    """;
            sendJson(exchange, 400, errorJson);
        });

        ApiException ex = assertThrows(
                ApiException.class,
                () -> client.actualizarEstadoPedido(
                        99,
                        EstadoPedido.LISTO,
                        EstadoPedido.ENTREGADO));
        assertEquals(400, ex.getStatusCode());
        assertEquals("PEDIDO_FINALIZADO", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("Estado terminal"));
    }

    @Test
    void debeCapturarErrorDeRedSinCerrarLaAplicacion() {
        server.stop(0);
        ApiException ex = assertThrows(ApiException.class, () -> client.listarProductos());
        assertEquals(0, ex.getStatusCode());
        assertEquals("NETWORK_ERROR", ex.getErrorCode());
    }

    private void sendJson(com.sun.net.httpserver.HttpExchange exchange, int status, String json)
            throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
