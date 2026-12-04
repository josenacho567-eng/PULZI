package com.example.pulzy.data.repository

import com.example.pulzy.data.EventRepository
import com.example.pulzy.data.EventStoreState
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.local.dao.EventDao
import com.example.pulzy.data.local.dao.UserDao
import com.example.pulzy.data.local.dao.VenueDao
import com.example.pulzy.data.local.entities.AccesoEstablecimientoEntity
import com.example.pulzy.data.local.entities.EstablecimientoEntity
import com.example.pulzy.data.local.entities.EventoEntity
import com.example.pulzy.data.local.entities.EventoGuardadoEntity
import com.example.pulzy.data.local.entities.TemaEntity
import com.example.pulzy.data.local.mappers.toDomain
import com.example.pulzy.data.local.mappers.toEntity
import com.example.pulzy.model.Establishment
import com.example.pulzy.model.Event
import com.example.pulzy.model.UbicacionEvento
import com.example.pulzy.model.VenueRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import java.util.UUID

class RoomEventRepository(
    private val eventDao: EventDao,
    private val venueDao: VenueDao,
    private val userDao: UserDao,
    externalScope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : EventRepository {

    override val state: StateFlow<EventStoreState> = observarEstadoEnBaseDeDatos()
        .stateIn(
            scope = externalScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = EventStoreState(emptyList(), emptyList())
        )

    override suspend fun createEstablishment(userId: String, name: String, location: String): Establishment =
        withContext(Dispatchers.IO) {
            if (userId.isBlank()) throw ExpectedFailure("Inicia sesión para crear un establecimiento.")
            if (name.isBlank() || location.isBlank()) throw ExpectedFailure("Completa el nombre y lugar del establecimiento.")

            val venueEntity = EstablecimientoEntity(
                id = UUID.randomUUID().toString(),
                nombre = name.trim(),
                ubicacion = location.trim(),
                creadorId = userId
            )
            guardarEstablecimientoEnBaseDeDatos(venueEntity)
            venueEntity.toDomain()
        }

    override suspend fun setAccess(
        actorId: String,
        establishmentId: String,
        userId: String,
        role: VenueRole,
        active: Boolean
    ): Establishment = withContext(Dispatchers.IO) {
        val venueEntity = obtenerEstablecimientoPorIdEnBaseDeDatos(establishmentId)
            ?: throw ExpectedFailure("No se encontró el establecimiento.")

        val accesos = obtenerAccesosPorEstablecimientoEnBaseDeDatos(establishmentId)
        val isOwner = venueEntity.creadorId == actorId
        val isAdmin = accesos.any { it.usuarioId == actorId && it.activo && it.rol == VenueRole.ADMIN }

        if (!isOwner && !isAdmin) {
            throw ExpectedFailure("No tienes permiso para dar acceso a este establecimiento.")
        }
        if (userId.isBlank()) throw ExpectedFailure("Introduce el ID del usuario.")

        val existingAccess = accesos.firstOrNull { it.usuarioId == userId }
        val accesoEntity = AccesoEstablecimientoEntity(
            id = existingAccess?.id ?: UUID.randomUUID().toString(),
            establecimientoId = establishmentId,
            usuarioId = userId,
            rol = role,
            activo = active
        )

        guardarAccesoEnBaseDeDatos(accesoEntity)
        val updatedAccesos = obtenerAccesosPorEstablecimientoEnBaseDeDatos(establishmentId).map { it.toDomain() }
        venueEntity.toDomain(accessList = updatedAccesos)
    }

    override suspend fun createEvent(
        actorId: String,
        title: String,
        topic: String,
        date: Date,
        location: String,
        description: String,
        establishmentId: String?,
        capacity: Int,
        priceCents: Int,
        ubicacion: UbicacionEvento?
    ): Event = withContext(Dispatchers.IO) {
        if (actorId.isBlank()) throw ExpectedFailure("Inicia sesión para crear un evento.")
        if (title.isBlank() || topic.isBlank() || location.isBlank()) throw ExpectedFailure("Completa título, tema y lugar.")
        if (capacity < 0 || priceCents < 0) throw ExpectedFailure("El cupo y el precio no pueden ser negativos.")
        if (!date.after(Date())) throw ExpectedFailure("La fecha del evento debe ser futura.")

        val venue = establishmentId?.let { id ->
            obtenerEstablecimientoPorIdEnBaseDeDatos(id)
                ?: throw ExpectedFailure("No se encontró el establecimiento.")
        }

        if (venue != null) {
            val accesos = obtenerAccesosPorEstablecimientoEnBaseDeDatos(venue.id)
            val isOwner = venue.creadorId == actorId
            val hasAccess = accesos.any {
                it.usuarioId == actorId && it.activo && (it.rol == VenueRole.ADMIN || it.rol == VenueRole.MANAGER)
            }
            if (!isOwner && !hasAccess) {
                throw ExpectedFailure("No tienes acceso activo para gestionar este establecimiento.")
            }
        }

        val temaMatch = obtenerTodosTemasEnBaseDeDatos().firstOrNull { it.nombre.equals(topic, ignoreCase = true) }

        val localDateTime = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime()
        val formattedDate = SimpleDateFormat("EEE d MMM · HH:mm", Locale.forLanguageTag("es-BO")).format(date)

        val event = Event(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            topic = topic.trim(),
            date = formattedDate,
            location = location.trim(),
            description = description.trim(),
            organizer = venue?.nombre ?: "Comunidad PULZI",
            isFree = priceCents == 0,
            ubicacion = ubicacion,
            fechaHora = localDateTime,
            venueId = venue?.id,
            creatorId = actorId,
            capacity = capacity,
            priceCents = priceCents
        )

        guardarEventoEnBaseDeDatos(event.toEntity(temaId = temaMatch?.id))
        event
    }

    override suspend fun canManage(actorId: String, event: Event): Boolean = withContext(Dispatchers.IO) {
        if (actorId.isBlank()) return@withContext false
        if (event.creatorId == actorId) return@withContext true
        val venueId = event.venueId ?: return@withContext false
        val accesos = obtenerAccesosPorEstablecimientoEnBaseDeDatos(venueId)
        accesos.any { it.usuarioId == actorId && it.activo && (it.rol == VenueRole.ADMIN || it.rol == VenueRole.MANAGER) }
    }

    override suspend fun closeRegistration(actorId: String, eventId: String): Event = withContext(Dispatchers.IO) {
        val eventEntity = obtenerEventoPorIdEnBaseDeDatos(eventId)
            ?: throw ExpectedFailure("No se encontró el evento.")
        val topicName = eventEntity.temaId?.let { temaId ->
            obtenerTodosTemasEnBaseDeDatos().firstOrNull { it.id == temaId }?.nombre
        } ?: "Comunidad"
        val domainEvent = eventEntity.toDomain(topicName = topicName)

        if (!canManage(actorId, domainEvent)) throw ExpectedFailure("No tienes permiso para gestionar este evento.")

        val closedEntity = eventEntity.copy(inscripcionCerrada = true)
        actualizarEventoEnBaseDeDatos(closedEntity)
        closedEntity.toDomain(topicName = topicName)
    }

    override suspend fun save(userId: String, eventId: String): Set<String> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) throw ExpectedFailure("Inicia sesión para guardar eventos.")
        val event = obtenerEventoPorIdEnBaseDeDatos(eventId)
            ?: throw ExpectedFailure("No se encontró el evento.")

        val currentSaved = obtenerEventosGuardadosIdsEnBaseDeDatos(userId).toSet()
        if (eventId in currentSaved) {
            eliminarEventoFavoritoEnBaseDeDatos(userId, event.id)
        } else {
            guardarEventoFavoritoEnBaseDeDatos(EventoGuardadoEntity(usuarioId = userId, eventoId = event.id))
        }

        obtenerEventosGuardadosIdsEnBaseDeDatos(userId).toSet()
    }

    override suspend fun search(query: String, filter: String, userId: String): List<Event> = withContext(Dispatchers.IO) {
        val currentEvents = state.value.events
        val saved = obtenerEventosGuardadosIdsEnBaseDeDatos(userId).toSet()

        val candidates = when (filter) {
            "★ Guardados" -> currentEvents.filter { it.id in saved }
            "Todos" -> currentEvents
            else -> currentEvents.filter { it.topic.equals(filter, ignoreCase = true) }
        }

        val term = query.trim()
        if (term.isEmpty()) candidates else candidates.filter {
            listOf(it.title, it.topic, it.location, it.description, it.organizer)
                .any { field -> field.contains(term, ignoreCase = true) }
        }
    }

    override suspend fun recommended(topics: Set<String>): List<Event> = withContext(Dispatchers.IO) {
        state.value.events.filter {
            it.topic in topics && it.startsAt?.isAfter(Instant.now()) == true
        }
    }

    // --- Funciones de base de datos ---

    private fun observarEstadoEnBaseDeDatos() = combine(
        eventDao.observeEventos(),
        venueDao.observeEstablecimientos(),
        userDao.observeTodosEventosGuardados()
    ) { eventosEntities, estEntities, guardadosEntities ->
        val temasMap = userDao.getTodosTemas().associateBy { it.id }

        val events = eventosEntities.map { entity ->
            val topicName = entity.temaId?.let { temasMap[it]?.nombre } ?: "Comunidad"
            entity.toDomain(topicName = topicName)
        }

        val establishments = estEntities.map { estEntity ->
            val accesos = venueDao.getAccesosByEstablecimientoId(estEntity.id).map { it.toDomain() }
            estEntity.toDomain(accessList = accesos)
        }

        val savedByUser = guardadosEntities
            .groupBy({ it.usuarioId }, { it.eventoId })
            .mapValues { it.value.toSet() }

        EventStoreState(
            events = events,
            establishments = establishments,
            savedByUser = savedByUser
        )
    }

    private suspend fun obtenerTodosTemasEnBaseDeDatos(): List<TemaEntity> = userDao.getTodosTemas()

    private suspend fun obtenerEstablecimientoPorIdEnBaseDeDatos(id: String): EstablecimientoEntity? =
        venueDao.getEstablecimientoById(id)

    private suspend fun guardarEstablecimientoEnBaseDeDatos(establecimiento: EstablecimientoEntity) {
        venueDao.insertEstablecimiento(establecimiento)
    }

    private suspend fun obtenerAccesosPorEstablecimientoEnBaseDeDatos(
        establecimientoId: String
    ): List<AccesoEstablecimientoEntity> = venueDao.getAccesosByEstablecimientoId(establecimientoId)

    private suspend fun guardarAccesoEnBaseDeDatos(acceso: AccesoEstablecimientoEntity) {
        venueDao.insertAcceso(acceso)
    }

    private suspend fun obtenerEventoPorIdEnBaseDeDatos(eventId: String): EventoEntity? =
        eventDao.getEventoById(eventId)

    private suspend fun guardarEventoEnBaseDeDatos(evento: EventoEntity) {
        eventDao.insertEvento(evento)
    }

    private suspend fun actualizarEventoEnBaseDeDatos(evento: EventoEntity) {
        eventDao.updateEvento(evento)
    }

    private suspend fun obtenerEventosGuardadosIdsEnBaseDeDatos(userId: String): List<String> =
        userDao.getEventosGuardadosIds(userId)

    private suspend fun guardarEventoFavoritoEnBaseDeDatos(guardado: EventoGuardadoEntity) {
        userDao.insertEventoGuardado(guardado)
    }

    private suspend fun eliminarEventoFavoritoEnBaseDeDatos(userId: String, eventId: String) {
        userDao.deleteEventoGuardado(userId, eventId)
    }
}
