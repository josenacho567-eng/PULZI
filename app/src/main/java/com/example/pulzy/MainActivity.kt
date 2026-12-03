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
    val state by appViewModel.state.collectAsState()
    val eventStore by appViewModel.eventStore.collectAsState()
    val bookingStore by appViewModel.bookingStore.collectAsState()
    val paymentStore by appViewModel.paymentStore.collectAsState()
    val socialStore by appViewModel.socialStore.collectAsState()
    val usuario = state.usuario ?: Usuario()
    val savedEventIds = eventStore.savedByUser[usuario.id].orEmpty()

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

    val onToggleSave: (String) -> Unit = appViewModel::saveEvent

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
                        listOf("Inicio" to "⌂", "Eventos" to "☆", "Planes" to "♧", "Social" to "✦", "Perfil" to "☺").forEach { (title, symbol) ->
                            NavigationBarItem(
                                selected = selectedTab == title,
                                onClick = {
                                    if (title == "Eventos" && selectedTab != "Eventos") appViewModel.setEventFilter("Todos")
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
                    "Eventos" -> EventsScreen(
                        events = appViewModel.searchEvents(state.eventQuery, state.eventFilter, usuario.id),
                        establishments = eventStore.establishments,
                        savedEventIds = savedEventIds,
                        searchQuery = state.eventQuery,
                        selectedFilter = state.eventFilter,
                        onSearchChange = appViewModel::setEventQuery,
                        onFilterChange = appViewModel::setEventFilter,
                        onToggleSave = onToggleSave,
                        canManage = { appViewModel.canManage(it, usuario.id) },
                        onCloseRegistration = appViewModel::closeEvent,
                        onCreateEstablishment = appViewModel::createEstablishment,
                        onSetAccess = appViewModel::setVenueAccess,
                        onCreateEvent = appViewModel::createEvent,
                        error = state.error,
                        modifier = Modifier.padding(padding)
                    )
                    "Planes" -> PlansScreen(
                        userId = usuario.id,
                        events = eventStore.events,
                        plans = bookingStore.plans,
                        reservations = bookingStore.reservations,
                        payments = paymentStore.payments,
                        receipts = paymentStore.receipts,
                        onRegisterPayment = appViewModel::registerPayment,
                        onConfirmPayment = appViewModel::confirmPayment,
                        onRejectPayment = appViewModel::rejectPayment,
                        onCreatePlan = appViewModel::createPlan,
                        onAddParticipant = appViewModel::addParticipant,
                        onRespond = appViewModel::respondToPlan,
                        onReserve = appViewModel::reserve,
                        onCancel = appViewModel::cancelReservation,
                        error = state.error,
                        modifier = Modifier.padding(padding)
                    )
                    "Social" -> SocialScreen(
                        userId = usuario.id,
                        groups = appViewModel.myGroups(usuario.id),
                        invitations = appViewModel.myInvitations(usuario.id),
                        connections = appViewModel.myConnections(usuario.id),
                        moments = socialStore.moments,
                        comments = socialStore.comments,
                        messagesFor = { appViewModel.conversation(usuario.id, it) },
                        onCreateGroup = appViewModel::createGroup,
                        onInvite = appViewModel::inviteToGroup,
                        onRespondInvite = appViewModel::respondToInvite,
                        onRequestConnection = appViewModel::requestConnection,
                        onAcceptConnection = appViewModel::acceptConnection,
                        onBlockConnection = appViewModel::blockConnection,
                        onSendMessage = appViewModel::sendMessage,
                        onPostMoment = appViewModel::postMoment,
                        onComment = appViewModel::comment,
                        error = state.error,
                        modifier = Modifier.padding(padding)
                    )
                    "Perfil" -> ProfileScreen(
                        usuario = usuario.copy(eventosGuardados = savedEventIds),
                        onUpdateLikedTopics = { appViewModel.updateProfile(usuario.nombre, usuario.universidad, usuario.fotoUri, it) },
                        onPhotoSelected = { appViewModel.updateProfile(usuario.nombre, usuario.universidad, it, usuario.temas) },
                        onUpdateProfile = { nombre, universidad ->
                            appViewModel.updateProfile(nombre, universidad, usuario.fotoUri, usuario.temas)
                        },
                        onRequestVerification = appViewModel::requestVerification,
                        onReviewVerification = appViewModel::reviewVerification,
                        error = state.error,
                        onNavigateToSavedEvents = {
                            appViewModel.setEventFilter("★ Guardados")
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
                        recommendedEvents = appViewModel.recommendedEvents(usuario.temas),
                        savedEventIds = savedEventIds,
                        onToggleSave = onToggleSave,
                        onNavigateToEvents = { topicFilter ->
                            appViewModel.setEventFilter(topicFilter ?: "Todos")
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
