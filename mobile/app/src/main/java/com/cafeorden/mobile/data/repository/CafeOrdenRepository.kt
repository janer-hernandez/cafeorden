package com.cafeorden.mobile.data.repository

import com.cafeorden.mobile.data.model.ApiErrorResponse
import com.cafeorden.mobile.data.model.Pedido
import com.cafeorden.mobile.data.model.PedidoCreate
import com.cafeorden.mobile.data.model.Producto
import com.cafeorden.mobile.data.remote.CafeOrdenApi
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

sealed class ApiResult<out T> {
    data class Success<T>(
        val data: T,
    ) : ApiResult<T>()

    data class Error(
        val code: String,
        val message: String,
        val httpStatus: Int = 0,
    ) : ApiResult<Nothing>()
}

interface CafeOrdenRepository {
    suspend fun listarProductos(
        categoria: String? = null,
        disponible: Boolean? = null,
    ): ApiResult<List<Producto>>

    suspend fun crearPedido(payload: PedidoCreate): ApiResult<Pedido>

    suspend fun buscarPedido(codigoOId: String): ApiResult<Pedido?>
}

class NetworkCafeOrdenRepository(
    private val api: CafeOrdenApi,
    private val gson: Gson = Gson(),
) : CafeOrdenRepository {
    override suspend fun listarProductos(
        categoria: String?,
        disponible: Boolean?,
    ): ApiResult<List<Producto>> =
        safeCall {
            api.listarProductos(categoria = categoria, disponible = disponible)
        }

    override suspend fun crearPedido(payload: PedidoCreate): ApiResult<Pedido> =
        safeCall {
            api.crearPedido(payload)
        }

    override suspend fun buscarPedido(codigoOId: String): ApiResult<Pedido?> =
        safeCall {
            val cleaned = codigoOId.trim()
            val numericId = cleaned.toIntOrNull()
            val matches =
                if (numericId != null && numericId >= 1) {
                    api.listarPedidos(id = numericId)
                } else {
                    api.listarPedidos(codigo = cleaned.uppercase())
                }
            matches.firstOrNull()
        }

    private suspend fun <T> safeCall(block: suspend () -> T): ApiResult<T> =
        try {
            ApiResult.Success(block())
        } catch (ex: HttpException) {
            parseHttpError(ex)
        } catch (ex: SocketTimeoutException) {
            ApiResult.Error(
                code = "TIMEOUT",
                message = "Tiempo de espera agotado al conectar con el servidor.",
            )
        } catch (ex: IOException) {
            ApiResult.Error(
                code = "NETWORK_ERROR",
                message = "No se pudo conectar con el servidor de CaféOrden. Verifica tu red o IP base.",
            )
        } catch (ex: Exception) {
            ApiResult.Error(
                code = "UNEXPECTED_ERROR",
                message = ex.message ?: "Ocurrió un error inesperado.",
            )
        }

    private fun parseHttpError(ex: HttpException): ApiResult.Error {
        val status = ex.code()
        val rawBody = ex.response()?.errorBody()?.string()
        if (!rawBody.isNullOrBlank()) {
            try {
                val parsed = gson.fromJson(rawBody, ApiErrorResponse::class.java)
                if (!parsed?.message.isNullOrBlank()) {
                    val details =
                        parsed.details
                            .mapNotNull { it.reason.takeIf(String::isNotBlank) }
                            .joinToString("; ")
                    val fullMsg =
                        if (details.isBlank()) {
                            parsed.message!!
                        } else {
                            "${parsed.message} ($details)"
                        }
                    return ApiResult.Error(
                        code = parsed.code ?: "HTTP_$status",
                        message = fullMsg,
                        httpStatus = status,
                    )
                }
            } catch (_: JsonSyntaxException) {
                // Cuerpo no JSON; usar mensaje controlado
            }
        }
        val fallback =
            if (status >= 500) {
                "El servidor presentó un error interno (HTTP $status). Intenta nuevamente."
            } else {
                "Error HTTP $status al procesar la solicitud."
            }
        return ApiResult.Error(code = "HTTP_$status", message = fallback, httpStatus = status)
    }
}
