package com.example.pulzy.model

/**
 * Modelo de dominio independiente de la red que representa la ubicación confirmada
 * de un [Establecimiento] o un [Evento].
 */
data class UbicacionEvento(
    val latitud: Double,
    val longitud: Double,
    val direccionLegible: String
) {
    init {
        require(latitud in -90.0..90.0) { "La latitud debe estar entre -90.0 y 90.0." }
        require(longitud in -180.0..180.0) { "La longitud debe estar entre -180.0 y 180.0." }
        require(direccionLegible.isNotBlank()) { "La dirección legible no puede estar vacía." }
    }
}
