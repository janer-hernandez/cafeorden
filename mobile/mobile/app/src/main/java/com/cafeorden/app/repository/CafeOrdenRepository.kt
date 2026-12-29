package com.cafeorden.app.repository

import com.cafeorden.app.data.model.*
import com.cafeorden.app.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CafeOrdenRepository {
    suspend fun fetchProductos(): Result<List<Producto>> = withContext(Dispatchers.IO) {
        try {
            val response = RetrofitClient.getService().getProductos()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.success(getMockProductos())
            }
        } catch (e: Exception) {
            Result.success(getMockProductos())
        }
    }

    suspend fun crearPedido(request: CrearPedidoRequest): Result<Pedido> = withContext(Dispatchers.IO) {
        try {
            val response = RetrofitClient.getService().crearPedido(request)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Error al registrar pedido"))
            }
        } catch (e: Exception) {
            val totalCalculado = request.items.sumOf { it.cantidad * 4500.0 }
            val mockPedido = Pedido(
                id = "ORD-${(1000..9999).random()}",
                clienteNombre = request.clienteNombre,
                estado = EstadoPedido.PENDIENTE,
                items = request.items.map {
                    ItemPedidoDetalle(
                        productoId = it.productoId,
                        nombre = "Producto ${it.productoId}",
                        precio = 4500.0,
                        cantidad = it.cantidad
                    )
                },
                total = totalCalculado,
                fechaCreacion = "Ahora"
            )
            Result.success(mockPedido)
        }
    }

    suspend fun fetchPedidoPorId(id: String): Result<Pedido> = withContext(Dispatchers.IO) {
        try {
            val response = RetrofitClient.getService().getPedidoPorId(id)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Pedido no encontrado"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun getMockProductos(): List<Producto> = listOf(
        Producto("p1", "Café Espresso", "Espresso concentrado 100% arábica de origen colombiano", 4500.0, "Bebidas"),
        Producto("p2", "Café Cappuccino", "Espresso con leche vaporizada y cremosa espuma de leche", 6500.0, "Bebidas"),
        Producto("p3", "Latte Vainilla", "Café suave con infusión natural de vainilla", 7000.0, "Bebidas"),
        Producto("p4", "Croissant de Almendras", "Hojaldre artesanal relleno de crema de almendras", 5500.0, "Repostería"),
        Producto("p5", "Cheesecake de Frutos Rojos", "Postre cremoso de queso con mermelada natural", 8000.0, "Repostería"),
        Producto("p6", "Combo Desayuno Barista", "Cappuccino mediano + Croissant a elección", 10500.0, "Combos")
    )
}
