package com.example.interfazandroid.data.remote

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitWalletClient {
    val defaultBaseUrls = listOf(
        "http://127.0.0.1:3000/api/",
        "http://10.0.2.2:3000/api/",
        "http://192.168.1.13:3000/api/"
    )

    private val offlineFriendlyClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(900, TimeUnit.MILLISECONDS)
        .readTimeout(1_200, TimeUnit.MILLISECONDS)
        .writeTimeout(1_200, TimeUnit.MILLISECONDS)
        .callTimeout(1_500, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(false)
        .build()

    fun createServices(
        baseUrls: List<String> = defaultBaseUrls,
        client: OkHttpClient = offlineFriendlyClient
    ): List<WalletApiService> {
        return baseUrls.map { baseUrl ->
            Retrofit.Builder()
                .baseUrl(baseUrl.ensureTrailingSlash())
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(WalletApiService::class.java)
        }
    }

    private fun String.ensureTrailingSlash(): String = if (endsWith("/")) this else "$this/"
}
