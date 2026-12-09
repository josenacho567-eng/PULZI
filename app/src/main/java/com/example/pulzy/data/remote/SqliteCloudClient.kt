package com.example.pulzy.data.remote

import com.example.pulzy.BuildConfig
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object SqliteCloudClient {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    // Cliente aislado: nunca envía la clave de LatLng ni registra credenciales en Logcat.
    val api: SqliteCloudApi by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                if (BuildConfig.SQLITE_CLOUD_TOKEN.isNotBlank()) {
                    request.url(chain.request().url.newBuilder()
                        .addQueryParameter("apikey", BuildConfig.SQLITE_CLOUD_TOKEN).build())
                }
                val response = chain.proceed(request.build())
                if (BuildConfig.DEBUG && !response.isSuccessful) {
                    // Solo la ruta fija de la función; nunca query, cuerpos ni cabeceras.
                    android.util.Log.e(
                        "PulzyAuth",
                        "SQLite Cloud: función=${response.request.url.encodedPath}; HTTP=${response.code}"
                    )
                }
                response
            }.build()
        Retrofit.Builder()
            .baseUrl("https://crgko7wzdk.g1.gateway.sqlite.cloud/v2/functions/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build().create(SqliteCloudApi::class.java)
    }
}
