package com.example.pulzy.data

import com.example.pulzy.model.DemoEvents
import com.example.pulzy.model.Establishment
import com.example.pulzy.model.Event
import com.example.pulzy.model.VenueAccess
import com.example.pulzy.model.VenueRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Date
import java.util.UUID

data class EventStoreState(
    val events: List<Event>,
    val establishments: List<Establishment>,
    val savedByUser: Map<String, Set<String>> = emptyMap()
)

interface EventRepository {
    val state: StateFlow<EventStoreState>
    suspend fun createEstablishment(userId: String, name: String, location: String): Establishment
    suspend fun setAccess(actorId: String, establishmentId: String, userId: String, role: VenueRole, active: Boolean): Establishment
    suspend fun createEvent(actorId: String, title: String, topic: String, date: Date, location: String,
                    description: String, establishmentId: String?, capacity: Int, priceCents: Int, ubicacion: com.example.pulzy.model.UbicacionEvento? = null): Event
    suspend fun closeRegistration(actorId: String, eventId: String): Event
    suspend fun save(userId: String, eventId: String): Set<String>
    suspend fun search(query: String, filter: String, userId: String): List<Event>
    suspend fun recommended(topics: Set<String>): List<Event>
    suspend fun canManage(actorId: String, event: Event): Boolean
}

class InMemoryEventRepository : EventRepository {
    private val mutable = MutableStateFlow(
        EventStoreState(DemoEvents.list, emptyList())
    )
    override val state: StateFlow<EventStoreState> = mutable

    override suspend fun createEstablishment(userId: String, name: String, location: String): Establishment {
        if (userId.isBlank()) throw ExpectedFailure("Inicia sesión para crear un establecimiento.")
        if (name.isBlank() || location.isBlank()) throw ExpectedFailure("Completa el nombre y lugar del establecimiento.")
        val venue = Establishment(UUID.randomUUID().toString(), name.trim(), location.trim(), userId)
        mutable.value = mutable.value.copy(establishments = mutable.value.establishments + venue)
        return venue
    }

    override suspend fun setAccess(actorId: String, establishmentId: String, userId: String, role: VenueRole, active: Boolean): Establishment {
        val venue = mutable.value.establishments.firstOrNull { it.id == establishmentId }
            ?: throw ExpectedFailure("No se encontró el establecimiento.")
        if (venue.creatorId != actorId && venue.access.none {
                it.userId == actorId && it.active && it.role == VenueRole.ADMIN
            }) throw ExpectedFailure("No tienes permiso para dar acceso a este establecimiento.")
        if (userId.isBlank()) throw ExpectedFailure("Introduce el ID del usuario.")
        val existingAccess = venue.access.firstOrNull { it.userId == userId }
        val updated = venue.copy(access = venue.access.filterNot { it.userId == userId } +
            VenueAccess(userId, role, active, existingAccess?.id ?: UUID.randomUUID().toString()))
        mutable.value = mutable.value.copy(establishments = mutable.value.establishments.map {
            if (it.id == venue.id) updated else it
        })
        return updated
    }

    override suspend fun createEvent(actorId: String, title: String, topic: String, date: Date, location: String,
                             description: String, establishmentId: String?, capacity: Int, priceCents: Int, ubicacion: com.example.pulzy.model.UbicacionEvento?): Event {
        if (actorId.isBlank()) throw ExpectedFailure("Inicia sesión para crear un evento.")
        if (title.isBlank() || topic.isBlank() || location.isBlank()) throw ExpectedFailure("Completa título, tema y lugar.")
        if (capacity < 0 || priceCents < 0) throw ExpectedFailure("El cupo y el precio no pueden ser negativos.")
        if (!date.after(Date())) throw ExpectedFailure("La fecha del evento debe ser futura.")
        val venue = establishmentId?.let { id ->
            mutable.value.establishments.firstOrNull { it.id == id } ?: throw ExpectedFailure("No se encontró el establecimiento.")
        }
        if (venue != null && venue.creatorId != actorId && venue.access.none {
                it.userId == actorId && it.active && (it.role == VenueRole.ADMIN || it.role == VenueRole.MANAGER)
            }) throw ExpectedFailure("No tienes acceso activo para gestionar este establecimiento.")
        val event = Event(
            id = UUID.randomUUID().toString(), title = title.trim(), topic = topic.trim(), date = java.text.SimpleDateFormat("EEE d MMM · HH:mm", java.util.Locale.forLanguageTag("es-BO")).format(date),
            fechaHora = date.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDateTime(), ubicacion = ubicacion,
            location = location.trim(), description = description.trim(), organizer = venue?.name ?: "Comunidad PULZI",
            isFree = priceCents == 0, venueId = venue?.id, creatorId = actorId,
            capacity = capacity, priceCents = priceCents
        )
        mutable.value = mutable.value.copy(events = mutable.value.events + event)
        return event
    }

    override suspend fun canManage(actorId: String, event: Event): Boolean {
        if (actorId.isBlank()) return false
        if (event.creatorId == actorId) return true
        val venue = mutable.value.establishments.firstOrNull { it.id == event.venueId } ?: return false
        return venue.access.any { it.userId == actorId && it.active &&
            (it.role == VenueRole.ADMIN || it.role == VenueRole.MANAGER) }
    }

    override suspend fun closeRegistration(actorId: String, eventId: String): Event {
        val event = mutable.value.events.firstOrNull { it.id == eventId } ?: throw ExpectedFailure("No se encontró el evento.")
        if (!canManage(actorId, event)) throw ExpectedFailure("No tienes permiso para gestionar este evento.")
        val closed = event.copy(registrationClosed = true)
        mutable.value = mutable.value.copy(events = mutable.value.events.map { if (it.id == eventId) closed else it })
        return closed
    }

    override suspend fun save(userId: String, eventId: String): Set<String> {
        if (userId.isBlank()) throw ExpectedFailure("Inicia sesión para guardar eventos.")
        if (mutable.value.events.none { it.id == eventId }) throw ExpectedFailure("No se encontró el evento.")
        val current = mutable.value.savedByUser[userId].orEmpty()
        val updated = if (eventId in current) current - eventId else current + eventId
        mutable.value = mutable.value.copy(savedByUser = mutable.value.savedByUser + (userId to updated))
        return updated
    }

    override suspend fun search(query: String, filter: String, userId: String): List<Event> {
        val saved = mutable.value.savedByUser[userId].orEmpty()
        val candidates = when (filter) {
            "★ Guardados" -> mutable.value.events.filter { it.id in saved }
            "Todos" -> mutable.value.events
            else -> mutable.value.events.filter { it.topic.equals(filter, ignoreCase = true) }
        }
        val term = query.trim()
        return if (term.isEmpty()) candidates else candidates.filter {
            listOf(it.title, it.topic, it.location, it.description, it.organizer)
                .any { field -> field.contains(term, ignoreCase = true) }
        }
    }

    override suspend fun recommended(topics: Set<String>): List<Event> =
        mutable.value.events.filter { it.topic in topics && it.startsAt?.isAfter(java.time.Instant.now()) == true }
}
