package com.example.pulzy.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Respuesta GeoJSON de geocodificación directa:
 * GET https://api.latlng.work/api?q=...&lang=es
 */
@Serializable
data class GeocodingResponseDto(
    val type: String? = null,
    val features: List<GeocodingFeatureDto> = emptyList()
)

@Serializable
data class GeocodingFeatureDto(
    val type: String? = null,
    val geometry: GeocodingGeometryDto? = null,
    val properties: GeocodingPropertiesDto? = null
)

@Serializable
data class GeocodingGeometryDto(
    val type: String? = null,
    /** En GeoJSON el orden es estrictamente [longitud, latitud]. */
    val coordinates: List<Double> = emptyList()
)

@Serializable
data class GeocodingPropertiesDto(
    val name: String? = null,
    val street: String? = null,
    @SerialName("housenumber") val houseNumber: String? = null,
    val city: String? = null,
    val state: String? = null,
    val country: String? = null,
    val postcode: String? = null,
    val type: String? = null
)

/**
 * Respuesta de autosugerencias:
 * GET https://suggest.latlng.work/autosuggest?q=...&limit=5&country=bo
 */
@Serializable
data class AutosuggestResponseDto(
    val type: String? = null,
    val query: String? = null,
    val count: Int? = null,
    val results: List<AutosuggestItemDto> = emptyList()
)

@Serializable
data class AutosuggestItemDto(
    val name: String? = null,
    val category: String? = null,
    val lat: Double? = null,
    val lon: Double? = null
)
