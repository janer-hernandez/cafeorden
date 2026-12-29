package com.cafeorden.app.data.remote

import com.cafeorden.app.data.model.CrearPedidoRequest
import com.cafeorden.app.data.model.EstadoPedido
import com.cafeorden.app.data.model.Pedido
import com.cafeorden.app.data.model.Producto
import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    @GET("api/productos")
    suspend fun getProductos(): Response<List<Producto>>

    @POST("api/pedidos")
    suspend fun crearPedido(@Body request: CrearPedidoRequest): Response<Pedido>

    @GET("api/pedidos/{id}")
    suspend fun getPedidoById(@Path("id") id: Int): Response<Pedido>

    @PATCH("api/pedidos/{id}/estado")
    suspend fun actualizarEstadoPedido(
        @Path("id") id: Int,
        @Query("estado") estado: EstadoPedido
    ): Response<Pedido>
}
