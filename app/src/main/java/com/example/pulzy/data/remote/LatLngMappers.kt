package com.example.pulzy.data.remote

import com.example.pulzy.model.SugerenciaDireccion
import com.example.pulzy.model.UbicacionEvento

/**
 * Funciones de mapeo DTO -> Modelo de dominio.
 * Centralizan la transformación de la respuesta remota para que un cambio en la API
 * no afecte al dominio ni a la UI.
 */

/**
 * Convierte un Feature GeoJSON a [UbicacionEvento].
 * CUIDADO: GeoJSON entrega las coordenadas en orden `[longitud, latitud]`.
 */
fun GeocodingFeatureDto.aUbicacionEvento(direccionRespaldo: String): UbicacionEvento? {
    val coords = geometry?.coordinates ?: return null
    if (coords.size < 2) return null

    val longitud = coords[0]
    val latitud = coords[1]
    if (latitud !in -90.0..90.0 || longitud !in -180.0..180.0) return null

    val direccionLegible = properties?.construirDireccionLegible()
        ?.takeIf { it.isNotBlank() }
        ?: direccionRespaldo.trim().takeIf { it.isNotBlank() }
        ?: return null

    return UbicacionEvento(
        latitud = latitud,
        longitud = longitud,
        direccionLegible = direccionLegible
    )
}

private fun GeocodingPropertiesDto.construirDireccionLegible(): String {
    val calleConNumero = listOfNotNull(
        street?.trim()?.takeIf { it.isNotEmpty() },
        houseNumber?.trim()?.takeIf { it.isNotEmpty() }
    ).joinToString(" ").takeIf { it.isNotEmpty() }

    return listOfNotNull(
        name?.trim()?.takeIf { it.isNotEmpty() },
        calleConNumero,
        city?.trim()?.takeIf { it.isNotEmpty() },
        state?.trim()?.takeIf { it.isNotEmpty() },
        country?.trim()?.takeIf { it.isNotEmpty() }
    ).distinct().joinToString(", ")
}

/**
 * Convierte un ítem de autosugerencias a [SugerenciaDireccion].
 * Descarta elementos incompletos o con coordenadas fuera de rango.
 */
fun AutosuggestItemDto.aSugerenciaDireccion(): SugerenciaDireccion? {
    val nombreLimpio = name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val latVal = lat ?: return null
    val lonVal = lon ?: return null
    if (latVal !in -90.0..90.0 || lonVal !in -180.0..180.0) return null

    return SugerenciaDireccion(
        nombre = nombreLimpio,
        categoria = category?.trim()?.takeIf { it.isNotEmpty() },
        latitud = latVal,
        longitud = lonVal
    )
}
