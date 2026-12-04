package com.example.pulzy.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.pulzy.domain.repository.WeatherRepository
import com.example.pulzy.domain.usecase.GetWeatherUseCase
import com.example.pulzy.ui.weather.WeatherViewModel

/**
 * Contenedor de inyección manual (Composition Root) para el módulo de Clima.
 */
object WeatherContainer {

    val weatherRepository: WeatherRepository by lazy {
        CityInfoContainer.repository
    }

    val getWeatherUseCase: GetWeatherUseCase by lazy {
        GetWeatherUseCase(repository = weatherRepository)
    }

    fun weatherViewModelFactory(): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(WeatherViewModel::class.java)) {
                "ViewModel desconocido: ${modelClass.name}"
            }
            return WeatherViewModel(
                getWeatherUseCase = getWeatherUseCase
            ) as T
        }
    }
}
