package com.cafeorden.app.data.remote

import com.cafeorden.app.data.model.CrearPedidoRequest
import com.cafeorden.app.data.model.Pedido
import com.cafeorden.app.data.model.Producto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface ApiService {
    @GET("api/productos")
    suspend fun getProductos(): Response<List<Producto>>

    @POST("api/pedidos")
    suspend fun crearPedido(@Body request: CrearPedidoRequest): Response<Pedido>

    @GET("api/pedidos/{id}")
    suspend fun getPedidoPorId(@Path("id") pedidoId: String): Response<Pedido>
}
