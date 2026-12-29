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
    fun `agregarAlCarrito incrementa correctamente el listado`() {
        val productoDemo = Producto("test-1", "Café Prueba", "Descripción", 5000.0)
        
        viewModel.agregarAlCarrito(productoDemo)

        val carritoActual = viewModel.carrito.value
        assertEquals(1, carritoActual.size)
        assertEquals("Café Prueba", carritoActual[0].producto.nombre)
        assertEquals(1, carritoActual[0].cantidad)
    }

    @Test
    fun `modificarCantidadCarrito remueve item si la cantidad llega a cero`() {
        val productoDemo = Producto("test-1", "Café Prueba", "Descripción", 5000.0)
        viewModel.agregarAlCarrito(productoDemo)

        viewModel.modificarCantidadCarrito("test-1", -1)

        val carritoActual = viewModel.carrito.value
        assertTrue(carritoActual.isEmpty())
    }
}
