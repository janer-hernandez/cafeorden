package com.cafeorden.app

import com.cafeorden.app.data.model.Producto
import com.cafeorden.app.ui.viewmodel.MainViewModel
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class MainViewModelTest {

    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        viewModel = MainViewModel()
    }

    @Test
    fun testAgregarAlCarrito() {
        val producto = Producto(1, "Café Espresso", "Espresso arábica", 4500.0, "Cafés")
        viewModel.agregarAlCarrito(producto)

        val carrito = viewModel.carrito.value
        assertEquals(1, carrito.size)
        assertEquals("Café Espresso", carrito[0].producto.nombre)
        assertEquals(1, carrito[0].cantidad)
    }

    @Test
    fun testEliminarDelCarrito() {
        val producto = Producto(1, "Café Espresso", "Espresso arábica", 4500.0, "Cafés")
        viewModel.agregarAlCarrito(producto)
        viewModel.eliminarDelCarrito(1)

        val carrito = viewModel.carrito.value
        assertTrue(carrito.isEmpty())
    }

    @Test
    fun testVaciarCarrito() {
        val producto = Producto(1, "Café Espresso", "Espresso arábica", 4500.0, "Cafés")
        viewModel.agregarAlCarrito(producto)
        viewModel.vaciarCarrito()

        assertTrue(viewModel.carrito.value.isEmpty())
    }
}
