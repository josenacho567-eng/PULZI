package com.example.pulzy.domain.repository

import com.example.pulzy.domain.model.WeatherSnapshot

/**
 * Contrato del repositorio para consultar el clima.
 */
interface WeatherRepository {
    /**
     * Obtiene la información del clima dentro de un [Result].
     */
    suspend fun getWeather(): Result<WeatherSnapshot>
}
