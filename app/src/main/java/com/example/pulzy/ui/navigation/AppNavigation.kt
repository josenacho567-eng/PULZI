package com.example.pulzy.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pulzy.PulziApp
import com.example.pulzy.PulziDestination
import com.example.pulzy.ui.Auth.AuthViewModel
import com.example.pulzy.ui.Auth.LoginScreen
import com.example.pulzy.ui.ubicacion.UbicacionEventoViewModel
import com.example.pulzy.ui.weather.WeatherViewModel

private const val RUTA_LOGIN = "login"
private const val RUTA_INICIO = "inicio"

@Composable
fun AppNavigation(
    authViewModel: AuthViewModel = viewModel(),
    ubicacionViewModel: UbicacionEventoViewModel? = null,
    weatherViewModel: WeatherViewModel? = null
) {
    val usuario by authViewModel.usuario.collectAsState()
    val haySesion = usuario != null
    var rutaActual by rememberSaveable {
        mutableStateOf(if (haySesion) RUTA_INICIO else RUTA_LOGIN)
    }

    // Reacción a los cambios de sesión: al entrar va a la app principal; al salir, al login.
    LaunchedEffect(haySesion) {
        rutaActual = if (haySesion) RUTA_INICIO else RUTA_LOGIN
    }

    when (rutaActual) {
        RUTA_LOGIN -> LoginScreen(viewModel = authViewModel)
        RUTA_INICIO -> PulziApp(
            showSplash = false,
            initialDestination = PulziDestination.Main,
            ubicacionViewModel = ubicacionViewModel,
            weatherViewModel = weatherViewModel
        )
    }
}
