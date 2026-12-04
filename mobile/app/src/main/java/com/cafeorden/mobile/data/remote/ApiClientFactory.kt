package com.cafeorden.mobile.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClientFactory {
    const val DEFAULT_EMULATOR_BASE_URL = "http://10.0.2.2:8000/"
    private const val TIMEOUT_SECONDS = 8L

    fun normalizeBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return DEFAULT_EMULATOR_BASE_URL
        }
        val withScheme =
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "http://$trimmed"
            }
        return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
    }

    fun create(baseUrl: String = DEFAULT_EMULATOR_BASE_URL): CafeOrdenApi {
        val normalized = normalizeBaseUrl(baseUrl)
        val okHttpClient =
            OkHttpClient
                .Builder()
                .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build()

        return Retrofit
            .Builder()
            .baseUrl(normalized)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CafeOrdenApi::class.java)
    }
}
