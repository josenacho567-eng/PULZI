package com.example.pulzy.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.pulzy.data.remote.RetrofitClient
import com.example.pulzy.data.repository.WeatherRepositoryImpl
import com.example.pulzy.domain.repository.WeatherRepository
import com.example.pulzy.domain.usecase.GetWeatherUseCase
import com.example.pulzy.ui.weather.WeatherViewModel

/**
 * Contenedor de inyección manual (Composition Root) para el módulo de Clima.
 * Sigue la convención del proyecto utilizada en [CalendarContainer].
 */
object WeatherContainer {

    val weatherRepository: WeatherRepository by lazy {
        WeatherRepositoryImpl(api = RetrofitClient.weatherApiService)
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
