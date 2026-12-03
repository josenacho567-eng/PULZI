package com.example.pulzy.ui.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pulzy.domain.usecase.GetWeatherUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel que expone el estado inmutable del clima de La Paz.
 * Sin Context ni composables dentro.
 */
class WeatherViewModel(
    private val getWeatherUseCase: GetWeatherUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    init {
        loadWeather()
    }

    /**
     * Reintenta la carga del clima si ocurrió un error.
     */
    fun retry() {
        loadWeather()
    }

    private fun loadWeather() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = getWeatherUseCase()
            result.onSuccess { snapshot ->
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        snapshot = snapshot,
                        errorMessage = null
                    )
                }
            }.onFailure { error ->
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        errorMessage = error.message
                    )
                }
            }
        }
    }
}
