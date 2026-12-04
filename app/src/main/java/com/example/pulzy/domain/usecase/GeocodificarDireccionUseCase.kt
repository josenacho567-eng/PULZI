package com.example.pulzy.domain.usecase

import com.example.pulzy.domain.error.GeocodingError
import com.example.pulzy.domain.error.Resultado
import com.example.pulzy.domain.repository.GeocodingRepository
import com.example.pulzy.model.UbicacionEvento

/**
 * Abstracción del caso de uso para geocodificar una dirección escrita.
 * Permite que los ViewModels dependan de una interfaz (DIP) en lugar de la implementación concreta.
 */
interface GeocodificarDireccion {
    suspend operator fun invoke(direccion: String): Resultado<UbicacionEvento>
}

/**
 * Caso de uso para resolver una dirección escrita en coordenadas y dirección legible.
 * Valida mínimo 2 caracteres antes de realizar una llamada de red.
 */
class GeocodificarDireccionUseCase(
    private val repository: GeocodingRepository
) : GeocodificarDireccion {
    override suspend operator fun invoke(direccion: String): Resultado<UbicacionEvento> {
        val direccionLimpia = direccion.trim()
        if (direccionLimpia.length < MINIMO_CARACTERES) {
            return Resultado.Error(GeocodingError.ConsultaMuyCorta(MINIMO_CARACTERES))
        }
        return repository.geocodificarDireccion(direccion = direccionLimpia)
    }

    companion object {
        const val MINIMO_CARACTERES = 2
    }
}
