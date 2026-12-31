package com.cafeorden.desktop.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cafeorden.desktop.model.Rol;
import com.cafeorden.desktop.model.Sesion;
import com.cafeorden.desktop.model.Usuario;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas de sesión, token y permisos (RF-18 de la ERS).
 */
class SessionServiceTest {
    private final List<String> cabeceras = new CopyOnWriteArrayList<>();
    private final List<String> cuerpos = new CopyOnWriteArrayList<>();
    private volatile int estadoProductos = 200;
    private HttpServer server;
    private CafeOrdenApiClient client;
    private SessionService service;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        responder("/api/v1/auth/login",
                "{\"token\":\"abc\",\"usuario\":\"ana\",\"rol\":\"OPERATIVO\",\"expira_en_segundos\":28800}");
        responder("/api/v1/auth/logout", "{}");
        responder("/api/v1/productos", "[]");
        responder("/api/v1/usuarios",
                "{\"id\":7,\"nombre\":\"beto\",\"rol\":\"OPERATIVO\",\"activo\":true}");
        server.start();
        client = new CafeOrdenApiClient("http://127.0.0.1:" + server.getAddress().getPort());
        service = new SessionService(client);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void debeEnviarElTokenSoloMientrasLaSesionEstaAbierta() throws Exception {
        Sesion sesion = service.iniciarSesion(" ana ", "x");
        client.listarProductos();
        service.cerrarSesion();
        client.listarProductos();

        assertEquals(Rol.OPERATIVO, sesion.rol());
        assertEquals(28800, sesion.expiraEnSegundos());
        assertEquals(List.of("null", "Bearer abc", "Bearer abc", "null"), cabeceras);
    }

    @Test
    void debeAvisarUnaSolaVezCuandoLaSesionVence() throws Exception {
        AtomicInteger avisos = new AtomicInteger();
        client.alVencerSesion(avisos::incrementAndGet);
        service.iniciarSesion("ana", "x");
        estadoProductos = 401;

        assertThrows(ApiException.class, client::listarProductos);
        assertThrows(ApiException.class, client::listarProductos);

        assertEquals(1, avisos.get());
    }

    @Test
    void debeExigirUsuarioYClaveSinLlamarALaApi() {
        assertThrows(IllegalArgumentException.class, () -> service.iniciarSesion(" ", "x"));
        assertThrows(IllegalArgumentException.class, () -> service.iniciarSesion("ana", ""));
        assertTrue(cabeceras.isEmpty());
    }

    @Test
    void elAdministradorDebeCrearLaCuentaConSuRolYSuToken() throws Exception {
        service.iniciarSesion("ana", "x");
        Usuario cuenta = service.crearUsuario(" beto ", "Cafe-2026-x", "Cafe-2026-x", Rol.OPERATIVO);

        assertEquals(new Usuario(7, "beto", Rol.OPERATIVO, true), cuenta);
        assertEquals("Bearer abc", cabeceras.get(1));
        assertTrue(cuerpos.get(1).contains("\"usuario\":\"beto\""));
        assertTrue(cuerpos.get(1).contains("\"rol\":\"OPERATIVO\""));
    }

    @Test
    void noDebeEnviarUnaCuentaConClavesDistintas() {
        assertThrows(IllegalArgumentException.class,
                () -> service.crearUsuario("beto", "Cafe-2026-x", "Cafe-2026-y", Rol.OPERATIVO));
        assertTrue(cabeceras.isEmpty());
    }

    @Test
    void noDebeMostrarElTokenAlImprimirLaSesion() {
        assertFalse(new Sesion("secreto", "ana", Rol.OPERATIVO, 60).toString().contains("secreto"));
    }

    @Test
    void cadaRolSoloGestionaLoSuyo() {
        assertTrue(PermissionPolicy.puedeGestionarProductos(Rol.ADMINISTRADOR));
        assertFalse(PermissionPolicy.puedeGestionarPedidos(Rol.ADMINISTRADOR));
        assertTrue(PermissionPolicy.puedeGestionarPedidos(Rol.OPERATIVO));
        assertFalse(PermissionPolicy.puedeGestionarProductos(Rol.OPERATIVO));
        assertTrue(PermissionPolicy.puedeGestionarUsuarios(Rol.ADMINISTRADOR));
        assertFalse(PermissionPolicy.puedeGestionarUsuarios(Rol.OPERATIVO));
    }

    @ParameterizedTest
    @CsvSource({
        "http://localhost:8000, false",
        "https://cafe.example, false",
        "http://192.168.1.10:8000, true",
        "http://localhost.example, true"
    })
    void debeDetectarConexionesSinCifrar(String url, boolean esperado) {
        assertEquals(esperado, SessionService.conexionSinCifrar(url));
    }

    private void responder(String ruta, String json) {
        server.createContext(ruta, exchange -> {
            cuerpos.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            cabeceras.add(String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")));
            byte[] cuerpo = json.getBytes(StandardCharsets.UTF_8);
            int estado = ruta.endsWith("productos") ? estadoProductos : 200;
            exchange.sendResponseHeaders(estado, cuerpo.length);
            exchange.getResponseBody().write(cuerpo);
            exchange.close();
        });
    }
}
