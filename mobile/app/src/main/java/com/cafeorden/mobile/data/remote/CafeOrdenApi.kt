package com.cafeorden.mobile.data.remote

import com.cafeorden.mobile.data.model.Pedido
import com.cafeorden.mobile.data.model.PedidoCreate
import com.cafeorden.mobile.data.model.Producto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface CafeOrdenApi {
    @GET("api/v1/productos")
    suspend fun listarProductos(
        @Query("categoria") categoria: String? = null,
        @Query("disponible") disponible: Boolean? = null,
    ): List<Producto>

    @POST("api/v1/pedidos")
    suspend fun crearPedido(
        @Body payload: PedidoCreate,
    ): Pedido

    @GET("api/v1/pedidos")
    suspend fun listarPedidos(
        @Query("estado") estado: String? = null,
        @Query("codigo") codigo: String? = null,
        @Query("id") id: Int? = null,
    ): List<Pedido>
}
