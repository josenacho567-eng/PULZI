package com.example.pulzy.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.pulzy.data.remote.RetrofitClient
import com.example.pulzy.data.repository.LatLngGeocodingRepository
import com.example.pulzy.domain.repository.GeocodingRepository
import com.example.pulzy.domain.usecase.BuscarSugerencias
import com.example.pulzy.domain.usecase.BuscarSugerenciasUseCase
import com.example.pulzy.domain.usecase.GeocodificarDireccion
import com.example.pulzy.domain.usecase.GeocodificarDireccionUseCase
import com.example.pulzy.model.UbicacionEvento
import com.example.pulzy.ui.ubicacion.UbicacionEventoViewModel

/**
 * Contenedor de inyección manual (Composition Root) para el módulo de geocodificación.
 * Enlaza abstracciones de dominio con implementaciones concretas compartiendo la única
 * instancia de Retrofit expuesta por [RetrofitClient].
 */
object GeocodingContainer {

    val geocodingRepository: GeocodingRepository by lazy {
        LatLngGeocodingRepository(api = RetrofitClient.api)
    }

    val buscarSugerencias: BuscarSugerencias by lazy {
        BuscarSugerenciasUseCase(repository = geocodingRepository)
    }

    val geocodificarDireccion: GeocodificarDireccion by lazy {
        GeocodificarDireccionUseCase(repository = geocodingRepository)
    }

    fun ubicacionEventoViewModelFactory(
        ubicacionEstablecimiento: UbicacionEvento? = null
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(UbicacionEventoViewModel::class.java)) {
                "ViewModel desconocido: ${modelClass.name}"
            }
            return UbicacionEventoViewModel(
                buscarSugerencias = buscarSugerencias,
                geocodificarDireccion = geocodificarDireccion,
                ubicacionEstablecimientoInicial = ubicacionEstablecimiento
            ) as T
        }
    }
}
