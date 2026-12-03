package com.example.pulzy.data.remote

import com.example.pulzy.BuildConfig
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Singleton que mantiene una ÚNICA instancia de [OkHttpClient] y una ÚNICA instancia de [Retrofit]
 * para toda la aplicación, siguiendo la regla del manual de Retrofit.
 *
 * Ambos endpoints de LatLng (geocoding en `api.latlng.work` y autosuggest en `suggest.latlng.work`)
 * comparten esta misma instancia de Retrofit gracias al parámetro `@Url` en [LatLngApiService.autosugerir].
 */
object RetrofitClient {

    private const val CONNECT_TIMEOUT_SECONDS = 10L
    private const val READ_TIMEOUT_SECONDS = 15L
    private const val WRITE_TIMEOUT_SECONDS = 15L

    val json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val authInterceptor: LatLngAuthInterceptor by lazy {
        LatLngAuthInterceptor(serverKey = BuildConfig.LATLNG_SERVER_KEY)
    }

    private val clienteHttp: OkHttpClient by lazy {
        val builder = OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
                // Evita exponer la clave en Logcat incluso en depuración.
                redactHeader(LatLngAuthInterceptor.HEADER_API_KEY)
            }
            builder.addInterceptor(logging)
        }

        builder.build()
    }

    /** Única instancia de Retrofit en toda la app (`baseUrl` termina en "/"). */
    val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(LatLngApiService.GEOCODING_BASE_URL)
            .client(clienteHttp)
            .addConverterFactory(json.asConverterFactory("application/json; charset=UTF-8".toMediaType()))
            .build()
    }

    val api: LatLngApiService by lazy {
        retrofit.create(LatLngApiService::class.java)
    }

    val holidayApiService: HolidayApiService by lazy {
        retrofit.create(HolidayApiService::class.java)
    }

    val weatherApiService: WeatherApiService by lazy {
        retrofit.create(WeatherApiService::class.java)
    }
}
