package com.example.pulzy.domain.usecase

import com.example.pulzy.domain.model.WeatherSnapshot
import com.example.pulzy.domain.repository.WeatherRepository

/**
 * Caso de uso para obtener la información del clima.
 */
class GetWeatherUseCase(
    private val repository: WeatherRepository
) {
    suspend operator fun invoke(): Result<WeatherSnapshot> {
        return repository.getWeather()
    }
}
