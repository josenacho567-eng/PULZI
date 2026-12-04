package com.example.pulzy.ui.mapa

import java.math.BigDecimal

/**
 * Constructor puro de URIs para abrir rutas en Google Maps usando ÚNICAMENTE
 * la latitud y longitud guardadas del evento (sin API key de Google ni llamadas a LatLng).
 */
object MapsUriBuilder {

    const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

    /**
     * URI nativa `geo:` que posiciona el marcador en las coordenadas exactas.
     * Ejemplo: `geo:-16.5082,-68.1289?q=-16.5082,-68.1289`
     */
    fun construirUriGeo(latitud: Double, longitud: Double): String {
        validarCoordenadas(latitud, longitud)
        val lat = formatearCoordenada(latitud)
        val lon = formatearCoordenada(longitud)
        return "geo:$lat,$lon?q=$lat,$lon"
    }

    /**
     * Enlace web oficial de Google Maps (respaldo cuando no hay app de mapas instalada).
     * Ejemplo: `https://www.google.com/maps/dir/?api=1&destination=-16.5082,-68.1289`
     */
    fun construirUrlWebComoLlegar(latitud: Double, longitud: Double): String {
        validarCoordenadas(latitud, longitud)
        val lat = formatearCoordenada(latitud)
        val lon = formatearCoordenada(longitud)
        return "https://www.google.com/maps/dir/?api=1&destination=$lat,$lon"
    }

    private fun validarCoordenadas(latitud: Double, longitud: Double) {
        require(latitud.isFinite() && latitud in -90.0..90.0) {
            "La latitud debe estar entre -90.0 y 90.0."
        }
        require(longitud.isFinite() && longitud in -180.0..180.0) {
            "La longitud debe estar entre -180.0 y 180.0."
        }
    }

    private fun formatearCoordenada(valor: Double): String {
        val normalizado = if (valor == 0.0) BigDecimal.ZERO else BigDecimal.valueOf(valor).stripTrailingZeros()
        return normalizado.toPlainString()
    }
}
