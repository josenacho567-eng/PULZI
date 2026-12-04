package com.example.pulzy.model

/**
 * Modelo de dominio para cada sugerencia devuelta mientras el organizador escribe una dirección.
 */
data class SugerenciaDireccion(
    val nombre: String,
    val categoria: String? = null,
    val latitud: Double,
    val longitud: Double
) {
    /** Convierte la sugerencia seleccionada en una [UbicacionEvento] lista para confirmar. */
    fun aUbicacionEvento(): UbicacionEvento = UbicacionEvento(
        latitud = latitud,
        longitud = longitud,
        direccionLegible = nombre
    )
}
