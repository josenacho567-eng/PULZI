package com.example.pulzy.domain.usecase

import com.example.pulzy.domain.error.GeocodingError
import com.example.pulzy.domain.error.Resultado
import com.example.pulzy.domain.repository.GeocodingRepository
import com.example.pulzy.model.SugerenciaDireccion

/**
 * Abstracción del caso de uso para buscar autosugerencias de direcciones.
 * Permite que los ViewModels dependan de una interfaz (DIP) y facilita pruebas unitarias sin red.
 */
interface BuscarSugerencias {
    suspend operator fun invoke(
        consulta: String,
        latitud: Double? = null,
        longitud: Double? = null,
        limite: Int = BuscarSugerenciasUseCase.LIMITE_POR_DEFECTO
    ): Resultado<List<SugerenciaDireccion>>
}

/**
 * Caso de uso para buscar autosugerencias mientras el organizador escribe una dirección.
 * Valida la regla de negocio de mínimo 2 caracteres antes de consumir cuota de red.
 */
class BuscarSugerenciasUseCase(
    private val repository: GeocodingRepository
) : BuscarSugerencias {
    override suspend operator fun invoke(
        consulta: String,
        latitud: Double?,
        longitud: Double?,
        limite: Int
    ): Resultado<List<SugerenciaDireccion>> {
        val consultaLimpia = consulta.trim()
        if (consultaLimpia.length < MINIMO_CARACTERES) {
            return Resultado.Error(GeocodingError.ConsultaMuyCorta(MINIMO_CARACTERES))
        }
        return repository.obtenerSugerencias(
            consulta = consultaLimpia,
            latitud = latitud,
            longitud = longitud,
            limite = limite
        )
    }

    companion object {
        const val MINIMO_CARACTERES = 2
        const val LIMITE_POR_DEFECTO = 5
    }
}
