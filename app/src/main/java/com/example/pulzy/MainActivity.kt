package com.example.pulzy

import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pulzy.model.PerfilCuenta
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.example.pulzy.di.GeocodingContainer
import com.example.pulzy.di.WeatherContainer
import com.example.pulzy.model.UbicacionEvento
import com.example.pulzy.ui.*
import com.example.pulzy.ui.evento.CrearEventoFormState
import com.example.pulzy.ui.evento.CrearEventoRoute
import com.example.pulzy.ui.pagos.PagosViewModel
import com.example.pulzy.ui.reservas.ReservasViewModel
import com.example.pulzy.ui.social.SocialViewModel
import com.example.pulzy.ui.theme.*
import com.example.pulzy.ui.ubicacion.UbicacionEventoViewModel
import com.example.pulzy.ui.weather.WeatherUiState
import com.example.pulzy.ui.weather.WeatherViewModel
import kotlinx.coroutines.delay

private val ubicacionEstablecimientoPorDefecto = UbicacionEvento(
    latitud = -16.5082,
    longitud = -68.1289,
    direccionLegible = "Av. 20 de Octubre 2164, Sopocachi, La Paz"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val ubicacionViewModel = ViewModelProvider(
            this,
            GeocodingContainer.ubicacionEventoViewModelFactory(
                ubicacionEstablecimiento = ubicacionEstablecimientoPorDefecto
            )
        )[UbicacionEventoViewModel::class.java]

        val weatherViewModel = ViewModelProvider(
            this,
            WeatherContainer.weatherViewModelFactory()
        )[WeatherViewModel::class.java]

        setContent {
            PulzyTheme {
                PulziApp(
                    ubicacionViewModel = ubicacionViewModel,
                    weatherViewModel = weatherViewModel
                )
            }
        }
    }
}

@Composable
fun PulziApp(
    showSplash: Boolean = true,
    initialDestination: PulziDestination = PulziDestination.Login,
    ubicacionViewModel: UbicacionEventoViewModel? = null,
    weatherViewModel: WeatherViewModel? = null,
    appViewModel: AppViewModel = viewModel(),
    reservasViewModel: ReservasViewModel = viewModel(),
    pagosViewModel: PagosViewModel = viewModel(),
    socialViewModel: SocialViewModel = viewModel()
) {
    val weatherUiState by weatherViewModel?.uiState?.collectAsState()
        ?: remember { mutableStateOf(WeatherUiState()) }
    val weatherSnapshot = weatherUiState.snapshot
    var loading by rememberSaveable { mutableStateOf(showSplash) }
    var currentDestination by rememberSaveable { mutableStateOf(initialDestination) }
    var selectedTab by rememberSaveable { mutableStateOf("Inicio") }

    var formCrearEvento by remember { mutableStateOf(CrearEventoFormState()) }
    val state by appViewModel.state.collectAsState()
    val eventStore by appViewModel.eventStore.collectAsState()
    val reservasUiState by reservasViewModel.uiState.collectAsState()
    val pagosUiState by pagosViewModel.uiState.collectAsState()
    val socialUiState by socialViewModel.uiState.collectAsState()
    val usuario = state.usuario ?: remember { PerfilCuenta() }
    val savedEventIds = usuario.eventosGuardados

    LaunchedEffect(Unit) {
        if (loading) {
            delay(1400)
            loading = false
        }
    }
    LaunchedEffect(state.usuario?.id) {
        if (state.usuario == null && currentDestination in listOf(PulziDestination.Main, PulziDestination.CreateEvent)) {
            currentDestination = PulziDestination.Login
        } else if (state.usuario != null && currentDestination in listOf(PulziDestination.Login, PulziDestination.Register)) {
            selectedTab = "Inicio"
            currentDestination = PulziDestination.Main
        }
    }

    BackHandler(enabled = !loading && currentDestination == PulziDestination.CreateEvent) { currentDestination = PulziDestination.Main }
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
                info = state.info,
                onForgotPassword = appViewModel::sendPasswordResetEmail,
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
            PulziDestination.CreateEvent -> {
                val vm = ubicacionViewModel ?: remember {
                    UbicacionEventoViewModel(
                        buscarSugerencias = GeocodingContainer.buscarSugerencias,
                        geocodificarDireccion = GeocodingContainer.geocodificarDireccion,
                        ubicacionEstablecimientoInicial = ubicacionEstablecimientoPorDefecto
                    )
                }
                if (state.error != null) AlertDialog(onDismissRequest = appViewModel::clearError, text = { Text(state.error.orEmpty()) },
                    confirmButton = { TextButton(onClick = appViewModel::clearError) { Text("Entendido") } })
                CrearEventoRoute(
                    formState = formCrearEvento,
                    ubicacionViewModel = vm,
                    onFormStateChange = { formCrearEvento = it },
                    onGuardarBorrador = { form, _ ->
                        formCrearEvento = form
                        selectedTab = "Eventos"
                        currentDestination = PulziDestination.Main
                    },
                    onPublicarEvento = { form, ubicacionConfirmada ->
                        val published = appViewModel.publishMappedEvent(form.titulo, "${form.fecha} ${form.hora}", ubicacionConfirmada,
                            form.lugarDescriptivo, form.descripcion, form.cupo, form.precioPorPersona)
                        if (!published) return@CrearEventoRoute
                        formCrearEvento = CrearEventoFormState()
                        vm.onCancelar()
                        appViewModel.setEventFilter("Todos")
                        selectedTab = "Eventos"
                        currentDestination = PulziDestination.Main
                    },
                    onVolver = {
                        currentDestination = PulziDestination.Main
                    }
                )
            }
            PulziDestination.Main -> {
                Scaffold(
                    containerColor = Paper,
                    bottomBar = {
                        PulziBottomBar(
                            selectedTab = when (selectedTab) { "Planes" -> "Grupos"; "Business" -> "Eventos"; else -> selectedTab },
                            savedCount = savedEventIds.size,
                            onSelectTab = { title ->
                                if (title == "Eventos" && selectedTab != "Eventos") {
                                    appViewModel.setEventFilter("Todos")
                                }
                                selectedTab = title
                            }
                        )
                    }
                ) { padding ->
                    val userInitials = remember(usuario.nombre) { extractInitials(usuario.nombre) }
                    when (selectedTab) {
                        "Eventos" -> EventsScreen(
                            savedEventIds = savedEventIds,
                            onToggleSave = onToggleSave,
                            events = eventStore.events,
                            initialFilter = state.eventFilter,
                            onBusinessClick = { selectedTab = "Business" },
                            userInitials = userInitials,
                            onAvatarClick = { selectedTab = "Perfil" },
                            onCreateEventClick = {
                                currentDestination = PulziDestination.CreateEvent
                            },
                            weather = weatherSnapshot,
                            modifier = Modifier.padding(padding)
                        )
                    "Business" -> BusinessScreen(
                        events = eventStore.events,
                        establishments = eventStore.establishments,
                        savedEventIds = savedEventIds,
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
                        plans = reservasUiState.planes,
                        reservations = reservasUiState.reservas,
                        payments = pagosUiState.pagos,
                        receipts = pagosUiState.comprobantes,
                        onRegisterPayment = { reservationId, reference, amountText ->
                            reservasViewModel.limpiarError()
                            pagosViewModel.registrarPago(reservationId, reference, amountText)
                        },
                        onConfirmPayment = { paymentId ->
                            reservasViewModel.limpiarError()
                            pagosViewModel.confirmarPago(paymentId)
                        },
                        onRejectPayment = { paymentId ->
                            reservasViewModel.limpiarError()
                            pagosViewModel.rechazarPago(paymentId)
                        },
                        onCreatePlan = { eventId, title ->
                            pagosViewModel.limpiarError()
                            reservasViewModel.crearPlan(eventId, title)
                        },
                        onAddParticipant = { planId, participantId ->
                            pagosViewModel.limpiarError()
                            reservasViewModel.agregarParticipante(planId, participantId)
                        },
                        onRespond = { planId, attending ->
                            pagosViewModel.limpiarError()
                            reservasViewModel.responderPlan(planId, attending)
                        },
                        onReserve = { planId ->
                            pagosViewModel.limpiarError()
                            reservasViewModel.reservar(planId)
                        },
                        onCancel = { reservationId ->
                            pagosViewModel.limpiarError()
                            reservasViewModel.cancelarReserva(reservationId)
                        },
                        error = reservasUiState.error ?: pagosUiState.error,
                        modifier = Modifier.padding(padding)
                    )
                    "Grupos" -> SocialScreen(
                        onOpenPlans = { selectedTab = "Planes" },
                        userId = usuario.id,
                        groups = socialUiState.grupos,
                        invitations = socialUiState.invitaciones,
                        connections = socialUiState.conexiones,
                        moments = socialUiState.momentos,
                        comments = socialUiState.comentarios,
                        messagesFor = { connectionId ->
                            socialUiState.mensajesPorConexion[connectionId].orEmpty()
                        },
                        onCreateGroup = socialViewModel::crearGrupo,
                        onInvite = socialViewModel::invitarAGrupo,
                        onRespondInvite = socialViewModel::responderInvitacion,
                        onRequestConnection = socialViewModel::solicitarConexion,
                        onAcceptConnection = socialViewModel::aceptarConexion,
                        onBlockConnection = socialViewModel::bloquearConexion,
                        onSendMessage = socialViewModel::enviarMensaje,
                        onPostMoment = socialViewModel::publicarMomento,
                        onComment = socialViewModel::comentarMomento,
                        error = socialUiState.error,
                        modifier = Modifier.padding(padding)
                    )
                    "Perfil" -> ProfileScreen(
                        usuario = usuario.copy(eventosGuardados = savedEventIds),
                        groupCount = socialUiState.grupos.size,
                        planCount = reservasUiState.planes.size,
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
                            savedEventIds = savedEventIds,
                            onToggleSave = onToggleSave,
                            events = eventStore.events,
                            onNavigateToEvents = { topicFilter ->
                                appViewModel.setEventFilter(topicFilter ?: "Todos")
                                selectedTab = "Eventos"
                            },
                            userName = usuario.nombre,
                            onNavigateToProfile = { selectedTab = "Perfil" },
                            weather = weatherSnapshot,
                            modifier = Modifier.padding(padding)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PulziBottomBar(
    selectedTab: String,
    savedCount: Int,
    onSelectTab: (String) -> Unit
) {
    val navItems: List<Pair<String, ImageVector>> = listOf(
        "Inicio" to PulziIcons.Home,
        "Eventos" to PulziIcons.Calendar,
        "Grupos" to PulziIcons.Users,
        "Perfil" to PulziIcons.User
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Paper.copy(alpha = 0.97f))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.dp, color = Line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.Top
        ) {
            navItems.forEach { (title, icon) ->
                val isSelected = selectedTab == title
                val tint = if (isSelected) Violet else NavInactive
                val interactionSource = remember { MutableInteractionSource() }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelectTab(title) }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Indicador superior estilo Figma (.bottom-nav .active:before)
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                            .background(if (isSelected) Violet else Color.Transparent)
                    )

                    Spacer(Modifier.height(9.dp))

                    if (title == "Eventos" && savedCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = Violet,
                                    contentColor = Color.White
                                ) {
                                    Text(
                                        text = "$savedCount",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = title,
                        color = tint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Preview(name = "Pulzi App - Login", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PulziAppLoginPreview() {
    PulzyTheme {
        PulziApp(showSplash = false, initialDestination = PulziDestination.Login)
    }
}

@Preview(name = "Pulzi App - Home", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PulziAppHomePreview() {
    PulzyTheme {
        PulziApp(showSplash = false, initialDestination = PulziDestination.Main)
    }
}
