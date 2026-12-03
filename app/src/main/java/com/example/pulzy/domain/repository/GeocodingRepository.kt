package com.example.pulzy.domain.repository

import com.example.pulzy.domain.error.Resultado
import com.example.pulzy.model.SugerenciaDireccion
import com.example.pulzy.model.UbicacionEvento

/**
 * Contrato de la capa de dominio para operaciones de geocodificación y autosugerencias.
 * Los Casos de Uso y ViewModels dependen únicamente de esta abstracción, nunca de Retrofit.
 */
interface GeocodingRepository {

    /**
     * Obtiene sugerencias de direcciones mientras el organizador escribe.
     */
    suspend fun obtenerSugerencias(
        consulta: String,
        latitud: Double? = null,
        longitud: Double? = null,
        limite: Int = 5
    ): Resultado<List<SugerenciaDireccion>>

    /**
     * Convierte una dirección textual en una [UbicacionEvento] con coordenadas y dirección legible.
     */
    suspend fun geocodificarDireccion(
        direccion: String,
        limite: Int = 1
    ): Resultado<UbicacionEvento>
}
