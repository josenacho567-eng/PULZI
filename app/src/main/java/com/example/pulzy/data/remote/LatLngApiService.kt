package com.example.pulzy.data.remote

import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url

/**
 * Contrato Retrofit para los dos endpoints de LatLng requeridos por la aplicación.
 * La cabecera X-Api-Key se inyecta automáticamente mediante [LatLngAuthInterceptor].
 */
interface LatLngApiService {

    /**
     * Geocodificación directa:
     * GET https://api.latlng.work/api?q=...&limit=...&lang=es
     */
    @GET("api")
    suspend fun geocodificar(
        @Query("q") consulta: String,
        @Query("limit") limite: Int? = null,
        @Query("lang") idioma: String = DEFAULT_LANG
    ): GeocodingResponseDto

    /**
     * Autosugerencias de direcciones:
     * GET https://suggest.latlng.work/autosuggest?q=...&lat=...&lon=...&limit=5&country=bo
     *
     * Usa [@Url] con valor por defecto porque el servicio vive en un subdominio distinto
     * (`suggest.latlng.work`) al de geocodificación (`api.latlng.work`), permitiendo además
     * redirigir la URL en pruebas con MockWebServer.
     */
    @GET
    suspend fun autosugerir(
        @Url url: String = AUTOSUGGEST_URL,
        @Query("q") consulta: String,
        @Query("lat") latitud: Double? = null,
        @Query("lon") longitud: Double? = null,
        @Query("limit") limite: Int = DEFAULT_AUTOSUGGEST_LIMIT,
        @Query("country") pais: String = DEFAULT_COUNTRY
    ): AutosuggestResponseDto

    companion object {
        const val GEOCODING_BASE_URL = "https://api.latlng.work/"
        const val AUTOSUGGEST_URL = "https://suggest.latlng.work/autosuggest"
        const val DEFAULT_LANG = "es"
        const val DEFAULT_COUNTRY = "bo"
        const val DEFAULT_AUTOSUGGEST_LIMIT = 5
    }
}
