package com.example.pulzy.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pulzy.model.DemoEvents
import com.example.pulzy.model.Establishment
import com.example.pulzy.model.Event
import com.example.pulzy.model.VenueRole
import com.example.pulzy.ui.theme.*

@Composable
fun EventsScreen(
    events: List<Event>,
    establishments: List<Establishment>,
    savedEventIds: Set<String>,
    searchQuery: String,
    selectedFilter: String,
    onSearchChange: (String) -> Unit,
    onFilterChange: (String) -> Unit,
    onToggleSave: (String) -> Unit,
    canManage: (Event) -> Boolean,
    onCloseRegistration: (String) -> Unit,
    onCreateEstablishment: (String, String) -> Unit,
    onSetAccess: (String, String, VenueRole, Boolean) -> Unit,
    onCreateEvent: (String, String, String, String, String, String?, String, String) -> Unit,
    error: String? = null,
    modifier: Modifier = Modifier
) {
    var selectedEvent by remember { mutableStateOf<Event?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var venueName by remember { mutableStateOf("") }
    var venueLocation by remember { mutableStateOf("") }
    var eventTitle by remember { mutableStateOf("") }
    var eventTopic by remember { mutableStateOf("Música") }
    var eventDate by remember { mutableStateOf("") }
    var eventLocation by remember { mutableStateOf("") }
    var eventDescription by remember { mutableStateOf("") }
    var eventCapacity by remember { mutableStateOf("20") }
    var eventPrice by remember { mutableStateOf("0") }
    var selectedVenueId by remember { mutableStateOf<String?>(null) }
    var accessUserId by remember { mutableStateOf("") }
    var accessRole by remember { mutableStateOf(VenueRole.MANAGER) }
    var accessActive by remember { mutableStateOf(true) }

    Page(modifier) {
        Heading("Encuentra tu plan", "Explora la agenda universitaria de La Paz, busca y guarda tus eventos.")
        PulziField(searchQuery, onSearchChange, "Buscar evento o lugar", placeholder = "Ej. Sopocachi, acústica, museos...")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (listOf("Todos", "★ Guardados") + DemoEvents.topics).forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onFilterChange(filter) },
                    label = { Text(if (filter == "★ Guardados") "$filter (${savedEventIds.size})" else filter) }
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (selectedFilter == "Todos") "Todos los eventos" else selectedFilter,
                color = Ink, fontWeight = FontWeight.Bold)
            Text("${events.size} plan(es)", color = Violet)
        }
        if (events.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Text("No encontramos resultados. Prueba otra búsqueda o filtro.", Modifier.padding(20.dp), color = Ink)
            }
        }
        events.forEach { event ->
            EventCard(event, event.id in savedEventIds, { onToggleSave(event.id) }, { selectedEvent = event })
            if (canManage(event) && !event.registrationClosed) {
                TextButton(onClick = { onCloseRegistration(event.id) }) { Text("Cerrar inscripciones de este evento") }
            }
        }
        if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
        PulziButton(if (showCreate) "Ocultar creación" else "Crear evento o establecimiento",
            { showCreate = !showCreate }, variant = PulziButtonVariant.Outline)
        if (showCreate) {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Nuevo establecimiento", fontWeight = FontWeight.Bold, color = Ink)
                    PulziField(venueName, { venueName = it }, "Nombre")
                    PulziField(venueLocation, { venueLocation = it }, "Lugar")
                    PulziButton("Crear establecimiento", { onCreateEstablishment(venueName, venueLocation) })
                    HorizontalDivider()
                    Text("Acceso al establecimiento", fontWeight = FontWeight.Bold, color = Ink)
                    Text("Comparte el ID de usuario desde Perfil y activa su acceso.", color = Ink)
                    PulziField(accessUserId, { accessUserId = it }, "ID del usuario")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(accessRole == VenueRole.MANAGER, { accessRole = VenueRole.MANAGER }, label = { Text("Gestor") })
                        FilterChip(accessRole == VenueRole.ADMIN, { accessRole = VenueRole.ADMIN }, label = { Text("Administrador") })
                        FilterChip(accessActive, { accessActive = !accessActive }, label = { Text(if (accessActive) "Activo" else "Revocado") })
                    }
                    establishments.forEach { venue ->
                        TextButton(onClick = {
                            onSetAccess(venue.id, accessUserId, accessRole, accessActive)
                        }) { Text("Aplicar acceso en ${venue.name}") }
                    }
                    HorizontalDivider()
                    Text("Nuevo evento", fontWeight = FontWeight.Bold, color = Ink)
                    PulziField(eventTitle, { eventTitle = it }, "Título")
                    PulziField(eventTopic, { eventTopic = it }, "Tema")
                    PulziField(eventDate, { eventDate = it }, "Fecha (AAAA-MM-DD HH:MM)")
                    PulziField(eventLocation, { eventLocation = it }, "Lugar")
                    PulziField(eventDescription, { eventDescription = it }, "Descripción")
                    PulziField(eventCapacity, { eventCapacity = it }, "Cupo")
                    PulziField(eventPrice, { eventPrice = it }, "Precio en centavos (0 = gratis)")
                    Text("Establecimiento: ${establishments.firstOrNull { it.id == selectedVenueId }?.name ?: "Independiente"}", color = Ink)
                    FilterChip(selectedVenueId == null, { selectedVenueId = null }, label = { Text("Independiente") })
                    establishments.forEach { venue ->
                        FilterChip(selectedVenueId == venue.id, { selectedVenueId = venue.id }, label = { Text(venue.name) })
                    }
                    PulziButton("Crear evento", {
                        onCreateEvent(eventTitle, eventTopic, eventDate, eventLocation, eventDescription,
                            selectedVenueId, eventCapacity, eventPrice)
                    })
                }
            }
        }
    }

    selectedEvent?.let { event ->
        EventDetailDialog(event, event.id in savedEventIds, { onToggleSave(event.id) }, { selectedEvent = null })
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun EventsPreview() {
    PulzyTheme {
        EventsScreen(
            events = DemoEvents.list, establishments = emptyList(), savedEventIds = emptySet(),
            searchQuery = "", selectedFilter = "Todos", onSearchChange = {}, onFilterChange = {},
            onToggleSave = {}, canManage = { false }, onCloseRegistration = {},
            onCreateEstablishment = { _, _ -> }, onSetAccess = { _, _, _, _ -> },
            onCreateEvent = { _, _, _, _, _, _, _, _ -> }
        )
    }
}
