package com.cafeorden.mobile

import com.cafeorden.mobile.data.model.EstadoPedido
import com.cafeorden.mobile.data.model.Pedido
import com.cafeorden.mobile.data.model.PedidoCreate
import com.cafeorden.mobile.data.model.PedidoItem
import com.cafeorden.mobile.data.model.Producto
import com.cafeorden.mobile.data.repository.ApiResult
import com.cafeorden.mobile.data.repository.CafeOrdenRepository
import com.cafeorden.mobile.ui.viewmodel.CafeOrdenViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CafeOrdenViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    private val capuchino =
        Producto(
            id = 1,
            nombre = "Capuchino Clásico",
            categoria = "Bebidas Calientes",
            precioUnitario = 8500.0,
            disponible = true,
        )
    private val croissantAgotado =
        Producto(
            id = 2,
            nombre = "Croissant",
            categoria = "Panadería",
            precioUnitario = 6000.0,
            disponible = false,
        )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun debeCalcularSubtotalesYTotalEnCarritoYRechazarAgotados() =
        runTest {
            val repo = FakeCafeOrdenRepository(productos = listOf(capuchino, croissantAgotado))
            val vm = CafeOrdenViewModel(repository = repo, ioDispatcher = testDispatcher)

            vm.cargarCatalogo()
            advanceUntilIdle()

            vm.agregarAlCarrito(capuchino)
            vm.agregarAlCarrito(capuchino)
            assertEquals(2, vm.uiState.value.cantidadTotalItems)
            assertEquals(17000.0, vm.uiState.value.totalCarrito, 0.01)

            // Intentar agregar producto agotado no modifica el carrito y muestra error claro
            vm.agregarAlCarrito(croissantAgotado)
            assertEquals(2, vm.uiState.value.cantidadTotalItems)
            assertNotNull(vm.uiState.value.errorMessage)
        }

    @Test
    fun debeConfirmarPedidoYAsignarCodigoParaSeguimiento() =
        runTest {
            val pedidoCreado =
                Pedido(
                    id = 1,
                    codigo = "ORD-0001",
                    clienteNombre = "Cliente Móvil",
                    estado = EstadoPedido.PENDIENTE,
                    items =
                        listOf(
                            PedidoItem(
                                productoId = 1,
                                productoNombre = "Capuchino Clásico",
                                precioUnitario = 8500.0,
                                cantidad = 1,
                                subtotal = 8500.0,
                            ),
                        ),
                    total = 8500.0,
                )
            val repo =
                FakeCafeOrdenRepository(
                    productos = listOf(capuchino),
                    pedidoRespuesta = ApiResult.Success(pedidoCreado),
                )
            val vm = CafeOrdenViewModel(repository = repo, ioDispatcher = testDispatcher)

            vm.agregarAlCarrito(capuchino)
            vm.confirmarPedido()
            advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals("ORD-0001", state.ultimoPedidoCreado?.codigo)
            assertEquals("ORD-0001", state.codigoSeguimiento)
            assertTrue(state.carrito.isEmpty())
            assertNull(state.errorMessage)
        }

    @Test
    fun debeManejarErrorDeRedSinCerrarLaAplicacion() =
        runTest {
            val repo =
                FakeCafeOrdenRepository(
                    catalogoError =
                        ApiResult.Error(
                            code = "NETWORK_ERROR",
                            message = "No se pudo conectar con el servidor.",
                        ),
                )
            val vm = CafeOrdenViewModel(repository = repo, ioDispatcher = testDispatcher)

            vm.cargarCatalogo()
            advanceUntilIdle()

            assertEquals("No se pudo conectar con el servidor.", vm.uiState.value.errorMessage)
            assertTrue(
                vm.uiState.value.todosLosProductos
                    .isEmpty(),
            )
        }

    @Test
    fun debeFiltrarCatalogoPorCategoriaYConsultarPedidoPorCodigo() =
        runTest {
            val pedidoListo =
                Pedido(
                    id = 5,
                    codigo = "ORD-0005",
                    clienteNombre = "Ana",
                    estado = EstadoPedido.LISTO,
                    total = 8500.0,
                )
            val repo =
                FakeCafeOrdenRepository(
                    productos = listOf(capuchino, croissantAgotado),
                    pedidoBusqueda = ApiResult.Success(pedidoListo),
                )
            val vm = CafeOrdenViewModel(repository = repo, ioDispatcher = testDispatcher)

            vm.cargarCatalogo()
            advanceUntilIdle()

            vm.seleccionarCategoria("Panadería")
            assertEquals(1, vm.uiState.value.productosFiltrados.size)
            assertEquals(
                "Croissant",
                vm.uiState.value.productosFiltrados
                    .first()
                    .nombre,
            )

            vm.actualizarCodigoSeguimiento("ORD-0005")
            vm.consultarPedidoSeguimiento()
            advanceUntilIdle()

            assertEquals(
                EstadoPedido.LISTO,
                vm.uiState.value.pedidoEnSeguimiento
                    ?.estado,
            )
        }

    private class FakeCafeOrdenRepository(
        private val productos: List<Producto> = emptyList(),
        private val catalogoError: ApiResult.Error? = null,
        private val pedidoRespuesta: ApiResult<Pedido> = ApiResult.Error("NO_CONFIG", "No configurado"),
        private val pedidoBusqueda: ApiResult<Pedido?> = ApiResult.Success(null),
    ) : CafeOrdenRepository {
        override suspend fun listarProductos(
            categoria: String?,
            disponible: Boolean?,
        ): ApiResult<List<Producto>> = catalogoError ?: ApiResult.Success(productos)

        override suspend fun crearPedido(payload: PedidoCreate): ApiResult<Pedido> = pedidoRespuesta

        override suspend fun buscarPedido(codigoOId: String): ApiResult<Pedido?> = pedidoBusqueda
    }
}
