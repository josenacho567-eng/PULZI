package com.example.pulzy.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pulzy.domain.model.WeatherSnapshot
import com.example.pulzy.model.DemoEvents
import com.example.pulzy.model.Event
import com.example.pulzy.ui.calendar.CalendarDialog
import com.example.pulzy.ui.theme.*

@Composable
fun EventsScreen(
    savedEventIds: Set<String>,
    onToggleSave: (String) -> Unit,
    modifier: Modifier = Modifier,
    events: List<Event> = DemoEvents.list,
    initialFilter: String = "Todos",
    userInitials: String = "EP",
    onAvatarClick: (() -> Unit)? = null,
    onCreateEventClick: (() -> Unit)? = null,
    onBusinessClick: (() -> Unit)? = null,
    weather: WeatherSnapshot? = null
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable(initialFilter) { mutableStateOf(initialFilter) }
    var selectedEventId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCalendarModal by rememberSaveable { mutableStateOf(false) }

    val selectedEventForDetail = remember(selectedEventId, events) {
        events.firstOrNull { it.id == selectedEventId }
    }

    // Lista de opciones de filtros de tema más la sección "★ Guardados"
    val filterOptions = listOf("Todos", "★ Guardados") + DemoEvents.topics

    // Filtrar la lista de eventos de acuerdo a la sección elegida y la búsqueda
    val filteredEvents = remember(selectedFilter, searchQuery, savedEventIds, events) {
        val candidates = when (selectedFilter) {
            "★ Guardados" -> events.filter { event -> savedEventIds.contains(event.id) }
            "Todos" -> events
            else -> events.filter { event -> event.topic.equals(selectedFilter, ignoreCase = true) }
        }

        if (searchQuery.isBlank()) {
            candidates
        } else {
            val query = searchQuery.trim().lowercase()
            candidates.filter { event ->
                event.title.lowercase().contains(query) ||
                    event.topic.lowercase().contains(query) ||
                    event.description.lowercase().contains(query) ||
                    event.location.lowercase().contains(query) ||
                    event.organizer.lowercase().contains(query)
            }
        }
    }

    val isShowingSaved = selectedFilter == "★ Guardados"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Paper)
    ) {
        PulziTopBar(
            title = "Eventos",
            userInitials = userInitials,
            onAvatarClick = onAvatarClick,
            action = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Botón para abrir el Calendario Mensual (Feriados y Fin de semana)
                    Surface(
                        onClick = { showCalendarModal = true },
                        color = SurfaceSubtle,
                        contentColor = Ink,
                        shape = CircleShape,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = PulziIcons.Calendar,
                                contentDescription = "Ver calendario de feriados",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Botón para Crear nuevo evento
                    if (onBusinessClick != null) TextButton(onClick = onBusinessClick) { Text("Business") }
                    if (onCreateEventClick != null) {
                        Surface(
                            onClick = onCreateEventClick,
                            color = SurfaceSubtle,
                            contentColor = Ink,
                            shape = CircleShape,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = PulziIcons.Plus,
                                    contentDescription = "Crear un nuevo evento",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Buscador estilo Figma (.search)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(13.dp),
                leadingIcon = {
                    Icon(
                        imageVector = PulziIcons.Search,
                        contentDescription = null,
                        tint = Muted,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = PulziIcons.Close,
                                contentDescription = "Limpiar búsqueda",
                                tint = Muted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else null,
                placeholder = {
                    Text(
                        text = "Buscar evento o lugar",
                        color = Muted.copy(alpha = 0.8f),
                        fontSize = 14.sp
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Ink,
                    unfocusedTextColor = Ink,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    cursorColor = Violet,
                    focusedBorderColor = Violet,
                    unfocusedBorderColor = Line
                )
            )

            // Chips horizontales estilo Figma (.chips)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filterOptions.forEach { filterName ->
                    val isSelected = selectedFilter == filterName
                    val isSavedTab = filterName == "★ Guardados"
                    val chipText = when {
                        isSavedTab -> "Guardados (${savedEventIds.size})"
                        else -> filterName
                    }

                    Surface(
                        color = if (isSelected) Violet else Color.White,
                        contentColor = if (isSelected) Color.White else Ink,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, if (isSelected) Violet else Line),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { selectedFilter = filterName }
                    ) {
                        Text(
                            text = chipText,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Banner de guardados estilo Figma (.saved-banner)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VioletSoft)
                    .clickable {
                        selectedFilter = if (isShowingSaved) "Todos" else "★ Guardados"
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (savedEventIds.isNotEmpty()) PulziIcons.BookmarkFilled else PulziIcons.Bookmark,
                    contentDescription = null,
                    tint = Violet,
                    modifier = Modifier.size(20.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (savedEventIds.size == 1) {
                            "1 evento guardado"
                        } else {
                            "${savedEventIds.size} eventos guardados"
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Violet
                    )
                    Text(
                        text = if (isShowingSaved) {
                            "Mostrando tus guardados · Toca para ver todos"
                        } else {
                            "Encuéntralos rápidamente aquí"
                        },
                        fontSize = 12.sp,
                        color = Ink.copy(alpha = 0.72f)
                    )
                }
                Icon(
                    imageVector = PulziIcons.ChevronRight,
                    contentDescription = null,
                    tint = Violet,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Título de sección estilo Figma (.section-title)
            PulziSectionTitle(
                title = when (selectedFilter) {
                    "★ Guardados" -> "Guardados"
                    "Todos" -> "En La Paz"
                    else -> selectedFilter
                },
                actionText = if (selectedFilter != "Todos" || searchQuery.isNotEmpty()) {
                    "Limpiar"
                } else {
                    "${filteredEvents.size} planes"
                },
                onActionClick = if (selectedFilter != "Todos" || searchQuery.isNotEmpty()) {
                    {
                        selectedFilter = "Todos"
                        searchQuery = ""
                    }
                } else null
            )

            // Lista de eventos o estado vacío estilo Figma
            if (filteredEvents.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Line),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SurfaceSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isShowingSaved) PulziIcons.Bookmark else PulziIcons.Search,
                                contentDescription = null,
                                tint = Violet,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = if (isShowingSaved) {
                                "No tienes eventos guardados"
                            } else {
                                "No encontramos resultados"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isShowingSaved) {
                                "Explora la agenda y toca el ícono de marcador para guardar tus planes preferidos."
                            } else {
                                "Prueba con otro término de búsqueda o cambia el filtro de tema."
                            },
                            fontSize = 13.sp,
                            color = Muted,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp
                        )

                        Spacer(Modifier.height(4.dp))

                        if (isShowingSaved) {
                            PulziButton(
                                text = "Ver todos los eventos",
                                onClick = { selectedFilter = "Todos" }
                            )
                        } else if (searchQuery.isNotEmpty()) {
                            PulziButton(
                                text = "Borrar búsqueda",
                                onClick = { searchQuery = "" }
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    filteredEvents.forEachIndexed { index, event ->
                        val isSaved = savedEventIds.contains(event.id)
                        val forecast = if (event.esAlAireLibre && event.fechaHora != null) {
                            weather?.forecastFor(event.fechaHora.toLocalDate())
                        } else null

                        EventCard(
                            event = event,
                            isSaved = isSaved,
                            onToggleSave = { onToggleSave(event.id) },
                            onDetailClick = { selectedEventId = event.id },
                            compact = index > 0,
                            forecast = forecast
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
        }
    }

    // Modal de detalle del evento
    selectedEventForDetail?.let { event ->
        EventDetailDialog(
            event = event,
            isSaved = savedEventIds.contains(event.id),
            onToggleSave = { onToggleSave(event.id) },
            onDismiss = { selectedEventId = null },
            weather = weather
        )
    }

    // Modal de Calendario de Feriados (sin eventos)
    if (showCalendarModal) {
        CalendarDialog(
            weatherSnapshot = weather,
            onDismiss = { showCalendarModal = false }
        )
    }
}

@Preview(name = "EventsScreen Preview - Todos", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun EventsScreenTodosPreview() {
    PulzyTheme {
        EventsScreen(
            savedEventIds = setOf("evt_1"),
            onToggleSave = {},
            userInitials = "MR"
        )
    }
}

@Preview(name = "EventsScreen Preview - Guardados", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun EventsScreenGuardadosPreview() {
    PulzyTheme {
        EventsScreen(
            savedEventIds = setOf("evt_1", "evt_3"),
            onToggleSave = {},
            initialFilter = "★ Guardados",
            userInitials = "MR"
        )
    }
}
