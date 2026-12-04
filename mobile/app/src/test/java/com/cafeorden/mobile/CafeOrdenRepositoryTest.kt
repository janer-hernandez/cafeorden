package com.cafeorden.mobile

import com.cafeorden.mobile.data.model.EstadoPedido
import com.cafeorden.mobile.data.model.PedidoCreate
import com.cafeorden.mobile.data.model.PedidoItemCreate
import com.cafeorden.mobile.data.remote.ApiClientFactory
import com.cafeorden.mobile.data.repository.ApiResult
import com.cafeorden.mobile.data.repository.NetworkCafeOrdenRepository
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CafeOrdenRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: NetworkCafeOrdenRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val api = ApiClientFactory.create(server.url("/").toString())
        repository = NetworkCafeOrdenRepository(api)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun debeParsearCatalogoYCrearPedidoCorrectamente() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody(
                        """
                        [{"id":1,"nombre":"Café Americano","categoria":"Bebidas Calientes",
                        "precio_unitario":5500.0,"disponible":true}]
                        """.trimIndent(),
                    ),
            )
            val catalogoResult = repository.listarProductos()
            assertTrue(catalogoResult is ApiResult.Success)
            val productos = (catalogoResult as ApiResult.Success).data
            assertEquals(1, productos.size)
            assertEquals("Café Americano", productos.first().nombre)

            server.enqueue(
                MockResponse()
                    .setResponseCode(201)
                    .setBody(
                        """
                        {"id":1,"codigo":"ORD-0001","cliente_nombre":"Laura",
                        "estado":"PENDIENTE","items":[],"total":11000.0}
                        """.trimIndent(),
                    ),
            )
            val pedidoResult =
                repository.crearPedido(
                    PedidoCreate(
                        clienteNombre = "Laura",
                        items = listOf(PedidoItemCreate(productoId = 1, cantidad = 2)),
                    ),
                )
            assertTrue(pedidoResult is ApiResult.Success)
            val pedido = (pedidoResult as ApiResult.Success).data
            assertEquals("ORD-0001", pedido.codigo)
            assertEquals(EstadoPedido.PENDIENTE, pedido.estado)
        }

    @Test
    fun debeParsearErrorHttp400YErrorDeRedSinExcepcionesNoControladas() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setResponseCode(400)
                    .setBody(
                        """
                        {"code":"PRODUCTO_NO_DISPONIBLE",
                        "message":"Producto agotado",
                        "details":[{"field":"items[0].producto_id","reason":"Agotado"}]}
                        """.trimIndent(),
                    ),
            )
            val httpError =
                repository.crearPedido(
                    PedidoCreate(
                        clienteNombre = "Laura",
                        items = listOf(PedidoItemCreate(productoId = 2, cantidad = 1)),
                    ),
                )
            assertTrue(httpError is ApiResult.Error)
            val err = httpError as ApiResult.Error
            assertEquals(400, err.httpStatus)
            assertEquals("PRODUCTO_NO_DISPONIBLE", err.code)
            assertTrue(err.message.contains("Agotado"))

            // Error de red (servidor caído)
            server.shutdown()
            val netError = repository.listarProductos()
            assertTrue(netError is ApiResult.Error)
            assertEquals("NETWORK_ERROR", (netError as ApiResult.Error).code)
        }
}
