package com.example.pulzy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pulzy.model.Usuario
import com.example.pulzy.ui.*
import com.example.pulzy.ui.theme.PulzyTheme
import kotlinx.coroutines.delay

enum class PulziDestination { Login, Register, Main }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { PulzyTheme { PulziApp() } }
    }
}

@Composable
fun PulziApp(
    showSplash: Boolean = true,
    initialDestination: PulziDestination = PulziDestination.Login,
    appViewModel: AppViewModel = viewModel()
) {
    var loading by rememberSaveable { mutableStateOf(showSplash) }
    var currentDestination by rememberSaveable { mutableStateOf(initialDestination) }
    var selectedTab by rememberSaveable { mutableStateOf("Inicio") }
    var eventsInitialFilter by rememberSaveable { mutableStateOf("Todos") }
    val state by appViewModel.state.collectAsState()
    val usuario = state.usuario ?: Usuario()
    val savedEventIds = usuario.eventosGuardados

    LaunchedEffect(Unit) {
        if (loading) {
            delay(1400)
            loading = false
        }
    }
    LaunchedEffect(state.usuario?.id) {
        if (state.usuario != null) {
            selectedTab = "Inicio"
            currentDestination = PulziDestination.Main
        }
    }

    BackHandler(enabled = !loading && currentDestination == PulziDestination.Register) {
        appViewModel.clearError()
        currentDestination = PulziDestination.Login
    }
    BackHandler(enabled = !loading && currentDestination == PulziDestination.Main && selectedTab != "Inicio") {
        selectedTab = "Inicio"
    }

    val onToggleSave: (String) -> Unit = { id ->
        val updated = if (savedEventIds.contains(id)) savedEventIds - id else savedEventIds + id
        appViewModel.updateUser(usuario.copy(eventosGuardados = updated))
    }

    if (loading) {
        SplashScreen()
    } else {
        when (currentDestination) {
            PulziDestination.Login -> LoginScreen(
                onLogin = appViewModel::login,
                onNavigateToRegister = {
                    appViewModel.clearError()
                    currentDestination = PulziDestination.Register
                },
                error = state.error,
                busy = state.busy
            )
            PulziDestination.Register -> RegisterScreen(
                onRegister = appViewModel::register,
                onNavigateToLogin = {
                    appViewModel.clearError()
                    currentDestination = PulziDestination.Login
                },
                error = state.error,
                busy = state.busy
            )
            PulziDestination.Main -> Scaffold(
                bottomBar = {
                    NavigationBar {
                        listOf("Inicio" to "⌂", "Eventos" to "☆", "Perfil" to "☺").forEach { (title, symbol) ->
                            NavigationBarItem(
                                selected = selectedTab == title,
                                onClick = {
                                    if (title == "Eventos" && selectedTab != "Eventos") eventsInitialFilter = "Todos"
                                    selectedTab = title
                                },
                                icon = {
                                    if (title == "Eventos" && savedEventIds.isNotEmpty()) {
                                        BadgedBox(badge = { Badge { Text("${savedEventIds.size}") } }) { Text(symbol) }
                                    } else Text(symbol)
                                },
                                label = { Text(title) }
                            )
                        }
                    }
                }
            ) { padding ->
                when (selectedTab) {
                    "Eventos" -> key(eventsInitialFilter) {
                        EventsScreen(
                            savedEventIds = savedEventIds,
                            onToggleSave = onToggleSave,
                            initialFilter = eventsInitialFilter,
                            modifier = Modifier.padding(padding)
                        )
                    }
                    "Perfil" -> ProfileScreen(
                        usuario = usuario,
                        onUpdateLikedTopics = { appViewModel.updateProfile(usuario.nombre, usuario.universidad, usuario.fotoUri, it) },
                        onPhotoSelected = { appViewModel.updateProfile(usuario.nombre, usuario.universidad, it, usuario.temas) },
                        onUpdateProfile = { nombre, universidad ->
                            appViewModel.updateProfile(nombre, universidad, usuario.fotoUri, usuario.temas)
                        },
                        onRequestVerification = appViewModel::requestVerification,
                        onReviewVerification = appViewModel::reviewVerification,
                        error = state.error,
                        onNavigateToSavedEvents = {
                            eventsInitialFilter = "★ Guardados"
                            selectedTab = "Eventos"
                        },
                        onLogout = {
                            appViewModel.logout()
                            currentDestination = PulziDestination.Login
                        },
                        modifier = Modifier.padding(padding)
                    )
                    else -> HomeScreen(
                        userLikedTopics = usuario.temas,
                        savedEventIds = savedEventIds,
                        onToggleSave = onToggleSave,
                        onNavigateToEvents = { topicFilter ->
                            eventsInitialFilter = topicFilter ?: "Todos"
                            selectedTab = "Eventos"
                        },
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
    }
}

@Preview(name = "Pulzi App - Login", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PulziAppLoginPreview() { PulzyTheme { PulziApp(showSplash = false) } }

@Preview(name = "Pulzi App - Home", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PulziAppHomePreview() {
    PulzyTheme { PulziApp(showSplash = false, initialDestination = PulziDestination.Main) }
}
