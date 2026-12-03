package com.example.pulzy.ui.weather

import com.example.pulzy.domain.model.WeatherSnapshot

/**
 * Estado inmutable de la UI para el clima de La Paz.
 */
data class WeatherUiState(
    val isLoading: Boolean = false,
    val snapshot: WeatherSnapshot? = null,
    val errorMessage: String? = null
)
