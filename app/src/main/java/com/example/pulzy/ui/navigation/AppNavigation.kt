package com.example.pulzy.ui.navigation

import androidx.compose.runtime.Composable
import com.example.pulzy.PulziApp
import com.example.pulzy.ui.ubicacion.UbicacionEventoViewModel
import com.example.pulzy.ui.weather.WeatherViewModel

/** Entrada alternativa que comparte el mismo flujo de autenticación que MainActivity. */
@Composable
fun AppNavigation(
    ubicacionViewModel: UbicacionEventoViewModel? = null,
    weatherViewModel: WeatherViewModel? = null
) {
    PulziApp(
        ubicacionViewModel = ubicacionViewModel,
        weatherViewModel = weatherViewModel
    )
}
