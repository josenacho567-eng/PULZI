package com.example.pulzy.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Interceptor de OkHttp encargado únicamente de adjuntar la cabecera de autenticación `X-Api-Key`.
 *
 * Por defecto usa [serverKey] para ambos endpoints. Si en el futuro `/autosuggest` requiere una
 * Maps Key separada (`pk_latlng_...`), basta con proveer [mapsKey] sin modificar las llamadas.
 */
class LatLngAuthInterceptor(
    private val serverKey: String,
    private val mapsKey: String = serverKey
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val host = original.url.host
        if (!host.endsWith("latlng.work") && !host.contains("localhost") && !host.contains("127.0.0.1")) {
            return chain.proceed(original)
        }

        val esAutosuggest = host.startsWith("suggest.") ||
            original.url.encodedPath.contains("autosuggest")

        val apiKey = if (esAutosuggest && mapsKey.isNotBlank()) mapsKey else serverKey

        val requestConAuth = original.newBuilder()
            .header(HEADER_API_KEY, apiKey)
            .build()

        return chain.proceed(requestConAuth)
    }

    companion object {
        const val HEADER_API_KEY = "X-Api-Key"
    }
}
