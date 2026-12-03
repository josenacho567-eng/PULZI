package com.example.pulzy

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
import com.example.pulzy.model.AccesoLocal
import com.example.pulzy.model.DemoEvents
import com.example.pulzy.model.Establecimiento
import com.example.pulzy.model.Event
import com.example.pulzy.model.Evento
import com.example.pulzy.model.RolLocal
import com.example.pulzy.model.UbicacionEvento
import com.example.pulzy.model.Usuario
import com.example.pulzy.ui.*
import com.example.pulzy.ui.evento.CrearEventoFormState
import com.example.pulzy.ui.evento.CrearEventoRoute
import com.example.pulzy.ui.theme.*
import com.example.pulzy.ui.ubicacion.UbicacionEventoViewModel
import com.example.pulzy.ui.weather.WeatherUiState
import com.example.pulzy.ui.weather.WeatherViewModel
import java.math.BigDecimal
import java.util.Date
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
    weatherViewModel: WeatherViewModel? = null
) {
    val weatherUiState by weatherViewModel?.uiState?.collectAsState()
        ?: remember { mutableStateOf(WeatherUiState()) }
    val weatherSnapshot = weatherUiState.snapshot
    var loading by rememberSaveable { mutableStateOf(showSplash) }
    var currentDestination by rememberSaveable { mutableStateOf(initialDestination) }
    var selectedTab by rememberSaveable { mutableStateOf("Inicio") }

    var usuario by remember { mutableStateOf(Usuario()) }
    var eventosCatalogo by remember { mutableStateOf(DemoEvents.list) }
    val eventosDominio = remember { DemoEvents.eventos.toMutableMap() }
    var formCrearEvento by remember { mutableStateOf(CrearEventoFormState()) }

    val userLikedTopics = usuario.temas
    val savedEventIds = usuario.eventosGuardados
    var eventsInitialFilter by rememberSaveable {
        mutableStateOf("Todos")
    }

    val onToggleSave: (String) -> Unit = { id ->
        eventosDominio[id]?.let { usuario = usuario.alternarGuardado(it) }
    }

    LaunchedEffect(Unit) {
        if (loading) {
            delay(1400)
            loading = false
        }
    }

    BackHandler(enabled = !loading && currentDestination == PulziDestination.Register) {
        currentDestination = PulziDestination.Login
    }

    BackHandler(enabled = !loading && currentDestination == PulziDestination.CreateEvent) {
        currentDestination = PulziDestination.Main
    }

    BackHandler(enabled = !loading && currentDestination == PulziDestination.Main && selectedTab != "Inicio") {
        selectedTab = "Inicio"
    }

    if (loading) {
        SplashScreen()
    } else {
        when (currentDestination) {
            PulziDestination.Login -> {
                LoginScreen(
                    onUserEntered = { nombre ->
                        usuario = Usuario(nombre = nombre.ifBlank { "Estudiante PULZI" })
                    },
                    onLoginSuccess = {
                        selectedTab = "Inicio"
                        currentDestination = PulziDestination.Main
                    },
                    onNavigateToRegister = {
                        currentDestination = PulziDestination.Register
                    }
                )
            }
            PulziDestination.Register -> {
                RegisterScreen(
                    onRegistrationData = { nombre, universidad, temas ->
                        usuario = Usuario(
                            nombre = nombre.ifBlank { "Estudiante PULZI" },
                            universidad = universidad.ifBlank { "UPB" }
                        ).elegirTemas(temas)
                    },
                    onRegisterSuccess = {
                        selectedTab = "Inicio"
                        currentDestination = PulziDestination.Main
                    },
                    onNavigateToLogin = {
                        currentDestination = PulziDestination.Login
                    }
                )
            }
            PulziDestination.CreateEvent -> {
                val vm = ubicacionViewModel ?: remember {
                    UbicacionEventoViewModel(
                        buscarSugerencias = GeocodingContainer.buscarSugerencias,
                        geocodificarDireccion = GeocodingContainer.geocodificarDireccion,
                        ubicacionEstablecimientoInicial = ubicacionEstablecimientoPorDefecto
                    )
                }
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
                        val nuevoNumero = eventosCatalogo.size + 1
                        val nuevoId = "evt_$nuevoNumero"
                        val lugarTexto = form.lugarDescriptivo.trim()
                            .ifBlank { ubicacionConfirmada.direccionLegible }
                        val precioLimpio = form.precioPorPersona.trim()
                        val precioNumero = precioLimpio
                            .replace(Regex("[^0-9.]"), "")
                            .toBigDecimalOrNull() ?: BigDecimal.ZERO
                        val esGratis = precioNumero.signum() == 0

                        val nuevoEventoUi = Event(
                            id = nuevoId,
                            title = form.titulo.trim(),
                            topic = DemoEvents.topics.first(),
                            date = "${form.fecha.trim()} · ${form.hora.trim()}",
                            location = lugarTexto,
                            description = form.descripcion.trim()
                                .ifBlank { "Evento publicado desde PULZI Business." },
                            organizer = form.establecimientoNombre,
                            isFree = esGratis,
                            cardBgColor = Color(0xFFE8DBFF),
                            ubicacion = ubicacionConfirmada
                        )

                        val establecimiento = Establecimiento(
                            id = nuevoNumero,
                            nombre = form.establecimientoNombre,
                            direccion = ubicacionEstablecimientoPorDefecto.direccionLegible,
                            cuentaDeCobro = "",
                            responsable = AccesoLocal(
                                id = nuevoNumero,
                                usuario = Usuario(id = -nuevoNumero, nombre = form.establecimientoNombre),
                                rol = RolLocal.ADMINISTRADOR
                            ),
                            ubicacion = ubicacionEstablecimientoPorDefecto
                        )
                        val nuevoEventoDominio = Evento(
                            id = nuevoNumero,
                            titulo = nuevoEventoUi.title,
                            fecha = Date(),
                            cupo = form.cupo.toIntOrNull() ?: 50,
                            precioPorPersona = precioNumero,
                            tema = DemoEvents.catalogoTemas.first(),
                            establecimiento = establecimiento,
                            ubicacion = ubicacionConfirmada
                        )
                        establecimiento.crearEvento(nuevoEventoDominio)
                        eventosDominio[nuevoId] = nuevoEventoDominio
                        eventosCatalogo = listOf(nuevoEventoUi) + eventosCatalogo

                        formCrearEvento = CrearEventoFormState()
                        vm.onCancelar()
                        eventsInitialFilter = "Todos"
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
                            selectedTab = selectedTab,
                            savedCount = savedEventIds.size,
                            onSelectTab = { title ->
                                if (title == "Eventos" && selectedTab != "Eventos") {
                                    eventsInitialFilter = "Todos"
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
                            events = eventosCatalogo,
                            initialFilter = eventsInitialFilter,
                            userInitials = userInitials,
                            onAvatarClick = { selectedTab = "Perfil" },
                            onCreateEventClick = {
                                currentDestination = PulziDestination.CreateEvent
                            },
                            weather = weatherSnapshot,
                            modifier = Modifier.padding(padding)
                        )
                        "Perfil" -> ProfileScreen(
                            usuario = usuario,
                            onUpdateLikedTopics = { usuario = usuario.elegirTemas(it) },
                            onPhotoSelected = { usuario = usuario.cambiarFoto(it) },
                            onNavigateToSavedEvents = {
                                eventsInitialFilter = "★ Guardados"
                                selectedTab = "Eventos"
                            },
                            onLogout = {
                                usuario = Usuario()
                                currentDestination = PulziDestination.Login
                            },
                            modifier = Modifier.padding(padding)
                        )
                        else -> HomeScreen(
                            userLikedTopics = userLikedTopics,
                            savedEventIds = savedEventIds,
                            onToggleSave = onToggleSave,
                            events = eventosCatalogo,
                            onNavigateToEvents = { topicFilter ->
                                eventsInitialFilter = topicFilter ?: "Todos"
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
