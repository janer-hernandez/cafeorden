package com.cafeorden.app.repository

import com.cafeorden.app.data.model.*
import com.cafeorden.app.data.remote.RetrofitClient

class CafeOrdenRepository {

    suspend fun fetchProductos(): Result<List<Producto>> {
        return try {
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

    suspend fun crearPedido(cliente: String, mesa: String, items: List<ItemCarrito>): Result<Pedido> {
        return try {
            val request = CrearPedidoRequest(
                cliente = cliente,
                mesa = mesa,
                items = items.map { ItemPedidoRequest(it.producto.id, it.cantidad) }
            )
            val response = RetrofitClient.getService().crearPedido(request)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.success(createMockPedido(cliente, mesa, items))
            }
        } catch (e: Exception) {
            Result.success(createMockPedido(cliente, mesa, items))
        }
    }

    suspend fun fetchPedido(id: Int): Result<Pedido> {
        return try {
            val response = RetrofitClient.getService().getPedidoById(id)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Error al consultar pedido"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun getMockProductos(): List<Producto> {
        return listOf(
            Producto(1, "Café Espresso", "Espresso concentrado 100% arábica", 4500.0, "Cafés"),
            Producto(2, "Cappuccino Tradicional", "Café espresso con leche al vapor y espuma suave", 6500.0, "Cafés"),
            Producto(3, "Latte Macchiato", "Leche cremosa manchada con espresso intenso", 7000.0, "Cafés"),
            Producto(4, "Croissant de Mantequilla", "Hojaldre artesanal recién horneado", 5000.0, "Repostería"),
            Producto(5, "Muffin de Arándanos", "Muffin esponjoso relleno de arándanos naturales", 5500.0, "Repostería"),
            Producto(6, "Té Chai Latte", "Té negro especiado con leche tibia y canela", 6800.0, "BebidasFrías")
        )
    }

    private fun createMockPedido(cliente: String, mesa: String, items: List<ItemCarrito>): Pedido {
        val total = items.sumOf { it.subtotal }
        val pedidoItems = items.map { PedidoItemResponse(it.producto, it.cantidad, it.subtotal) }
        return Pedido(
            id = (100..999).random(),
            cliente = cliente,
            mesa = mesa,
            estado = EstadoPedido.PENDIENTE,
            total = total,
            items = pedidoItems,
            fechaCreacion = "2026-12-21 00:30"
        )
    }
}
