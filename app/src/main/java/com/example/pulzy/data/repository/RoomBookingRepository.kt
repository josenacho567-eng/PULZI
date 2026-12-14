package com.example.pulzy.data.repository

import com.example.pulzy.data.BookingRepository
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.local.PulziDatabase
import com.example.pulzy.data.remote.SqliteCloudDataSource
import com.example.pulzy.data.local.dao.BookingDao
import com.example.pulzy.data.local.dao.EventDao
import com.example.pulzy.data.local.dao.UserDao
import com.example.pulzy.data.local.entities.EventoEntity
import com.example.pulzy.data.local.entities.PlanEntity
import com.example.pulzy.data.local.entities.PlanParticipanteEntity
import com.example.pulzy.data.local.entities.ReservaEntity
import com.example.pulzy.data.local.entities.ReservaParticipanteEntity
import com.example.pulzy.data.local.mappers.toDomain
import com.example.pulzy.model.Attendance
import com.example.pulzy.model.PlanSalida
import com.example.pulzy.model.Reservation
import com.example.pulzy.model.ReservationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.Date
import java.util.UUID

class RoomBookingRepository(
    private val database: PulziDatabase,
    private val bookingDao: BookingDao = database.bookingDao(),
    private val eventDao: EventDao = database.eventDao(),
    private val userDao: UserDao = database.userDao(),
    private val now: () -> Date = { Date() },
    private val cloud: SqliteCloudDataSource? = null
) : BookingRepository {

    override fun observarPlanesDelUsuario(userId: String): Flow<List<PlanSalida>> {
        if (userId.isBlank()) return flowOf(emptyList())
        return leerPlanesEnBaseDeDatos(userId)
    }

    override fun observarReservasDelUsuario(userId: String): Flow<List<Reservation>> {
        if (userId.isBlank()) return flowOf(emptyList())
        return leerReservasEnBaseDeDatos(userId)
    }

    override suspend fun createPlan(creatorId: String, eventId: String, title: String): PlanSalida =
        withContext(Dispatchers.IO) {
            if (creatorId.isBlank()) throw ExpectedFailure("Inicia sesión para crear un plan.")
            if (title.isBlank()) throw ExpectedFailure("Introduce un título para el plan.")

            ejecutarTransaccionEnBaseDeDatos {
                if (!existeUsuarioEnBaseDeDatos(creatorId)) {
                    throw ExpectedFailure("No se encontró el usuario.")
                }
                if (obtenerEventoEnBaseDeDatos(eventId) == null) {
                    throw ExpectedFailure("No se encontró el evento.")
                }

                val plan = PlanEntity(
                    id = UUID.randomUUID().toString(),
                    creadorId = creatorId,
                    eventoId = eventId,
                    titulo = title.trim()
                )
                val creadorParticipante = PlanParticipanteEntity(
                    planId = plan.id,
                    usuarioId = creatorId,
                    asistencia = Attendance.CONFIRMED
                )

                guardarPlanEnBaseDeDatos(plan, creadorParticipante)
                plan.toDomain(mapOf(creatorId to Attendance.CONFIRMED))
            }
        }

    override suspend fun addParticipant(actorId: String, planId: String, userId: String): PlanSalida =
        withContext(Dispatchers.IO) {
            ejecutarTransaccionEnBaseDeDatos {
                val plan = obtenerPlanEnBaseDeDatos(planId)
                    ?: throw ExpectedFailure("No se encontró el plan.")
                if (plan.creadorId != actorId) {
                    throw ExpectedFailure("Solo quien creó el plan puede invitar.")
                }
                val cleanUserId = userId.trim()
                if (cleanUserId.isBlank()) {
                    throw ExpectedFailure("Introduce el ID del participante.")
                }
                if (!existeUsuarioEnBaseDeDatos(cleanUserId)) {
                    throw ExpectedFailure("No se encontró el usuario.")
                }

                val participantes = obtenerParticipantesDePlanEnBaseDeDatos(planId)
                if (participantes.any { it.usuarioId == cleanUserId }) {
                    throw ExpectedFailure("Este usuario ya está en el plan.")
                }

                val nuevo = PlanParticipanteEntity(
                    planId = planId,
                    usuarioId = cleanUserId,
                    asistencia = Attendance.INVITED
                )
                guardarParticipanteEnBaseDeDatos(nuevo)

                val actualizados = (participantes + nuevo).associate { it.usuarioId to it.asistencia }
                plan.toDomain(actualizados)
            }
        }

    override suspend fun respond(userId: String, planId: String, attending: Boolean): PlanSalida =
        withContext(Dispatchers.IO) {
            ejecutarTransaccionEnBaseDeDatos {
                val plan = obtenerPlanEnBaseDeDatos(planId)
                    ?: throw ExpectedFailure("No se encontró el plan.")
                val participantes = obtenerParticipantesDePlanEnBaseDeDatos(planId)
                if (participantes.none { it.usuarioId == userId }) {
                    throw ExpectedFailure("No tienes una invitación a este plan.")
                }
                if (contarReservasActivasDePlanEnBaseDeDatos(planId) > 0) {
                    throw ExpectedFailure("No se puede cambiar asistencia después de reservar.")
                }

                val estado = if (attending) Attendance.CONFIRMED else Attendance.DECLINED
                actualizarAsistenciaEnBaseDeDatos(
                    PlanParticipanteEntity(
                        planId = planId,
                        usuarioId = userId,
                        asistencia = estado
                    )
                )

                val actualizados = obtenerParticipantesDePlanEnBaseDeDatos(planId)
                    .associate { it.usuarioId to it.asistencia }
                plan.toDomain(actualizados)
            }
        }

    override suspend fun reserve(actorId: String, planId: String): Reservation =
        withContext(Dispatchers.IO) {
            ejecutarTransaccionEnBaseDeDatos {
                val plan = obtenerPlanEnBaseDeDatos(planId)
                    ?: throw ExpectedFailure("No se encontró el plan.")
                if (plan.creadorId != actorId) {
                    throw ExpectedFailure("Solo quien creó el plan puede reservar.")
                }

                val event = obtenerEventoEnBaseDeDatos(plan.eventoId)
                    ?: throw ExpectedFailure("No se encontró el evento.")
                if (event.inscripcionCerrada) {
                    throw ExpectedFailure("Las inscripciones están cerradas.")
                }

                val start = Instant.ofEpochMilli(event.fechaMillis)
                if (!start.isAfter(now().toInstant())) {
                    throw ExpectedFailure("El evento ya comenzó o pasó.")
                }

                val people = obtenerParticipantesDePlanEnBaseDeDatos(planId)
                    .filter { it.asistencia == Attendance.CONFIRMED }
                    .map { it.usuarioId }
                    .toSet()
                if (people.isEmpty()) {
                    throw ExpectedFailure("Confirma al menos un participante.")
                }

                if (contarReservasActivasDePlanEnBaseDeDatos(planId) > 0) {
                    throw ExpectedFailure("Este plan ya tiene una reserva activa.")
                }

                val occupiedIds = obtenerParticipantesActivosDeEventoEnBaseDeDatos(event.id)
                if (occupiedIds.any { it in people }) {
                    throw ExpectedFailure("Un participante ya tiene reserva para este evento.")
                }

                val taken = occupiedIds.size
                if (event.cupo - taken < people.size) {
                    throw ExpectedFailure("No hay cupos suficientes.")
                }

                val total = try {
                    Math.multiplyExact(event.precioCentavos, people.size)
                } catch (_: ArithmeticException) {
                    throw ExpectedFailure("El importe de la reserva es demasiado grande.")
                }

                val reserva = ReservaEntity(
                    id = UUID.randomUUID().toString(),
                    planId = plan.id,
                    eventoId = event.id,
                    totalCentavos = total,
                    pagadoCentavos = 0,
                    expiraEnMillis = event.fechaMillis,
                    estado = if (total == 0) ReservationStatus.CONFIRMED else ReservationStatus.PENDING
                )
                val reservaParticipantes = people.map { uid ->
                    ReservaParticipanteEntity(reservaId = reserva.id, usuarioId = uid)
                }

                guardarReservaEnBaseDeDatos(reserva, reservaParticipantes)
                reserva.toDomain(people)
            }
        }

    override suspend fun cancel(actorId: String, reservationId: String): Reservation =
        withContext(Dispatchers.IO) {
            ejecutarTransaccionEnBaseDeDatos {
                val reserva = obtenerReservaEnBaseDeDatos(reservationId)
                    ?: throw ExpectedFailure("No se encontró la reserva.")
                val plan = obtenerPlanEnBaseDeDatos(reserva.planId)
                    ?: throw ExpectedFailure("No se encontró el plan.")
                if (plan.creadorId != actorId) {
                    throw ExpectedFailure("Solo quien creó el plan puede cancelar la reserva.")
                }
                if (reserva.estado == ReservationStatus.CANCELED) {
                    throw ExpectedFailure("La reserva ya está cancelada.")
                }
                if (!Date(reserva.expiraEnMillis).after(now())) {
                    throw ExpectedFailure("El evento ya comenzó; no se puede cancelar la reserva.")
                }

                val updated = reserva.copy(estado = ReservationStatus.CANCELED)
                actualizarReservaEnBaseDeDatos(updated)

                val participantIds = obtenerParticipantesDeReservaEnBaseDeDatos(reservationId)
                    .map { it.usuarioId }
                    .toSet()
                updated.toDomain(participantIds)
            }
        }

    override suspend fun applyConfirmedPayment(reservationId: String, amountCents: Int): Reservation =
        withContext(Dispatchers.IO) {
            ejecutarTransaccionEnBaseDeDatos {
                val reserva = obtenerReservaEnBaseDeDatos(reservationId)
                    ?: throw ExpectedFailure("No se encontró la reserva.")
                if (reserva.estado != ReservationStatus.PENDING || !Date(reserva.expiraEnMillis).after(now())) {
                    throw ExpectedFailure("La reserva está vencida o no admite pagos.")
                }
                if (amountCents <= 0 || amountCents > reserva.totalCentavos - reserva.pagadoCentavos) {
                    throw ExpectedFailure("El pago supera el importe pendiente.")
                }

                val paid = reserva.pagadoCentavos + amountCents
                val updated = reserva.copy(
                    pagadoCentavos = paid,
                    estado = if (paid == reserva.totalCentavos) ReservationStatus.CONFIRMED else ReservationStatus.PENDING
                )
                actualizarReservaEnBaseDeDatos(updated)

                val participantIds = obtenerParticipantesDeReservaEnBaseDeDatos(reservationId)
                    .map { it.usuarioId }
                    .toSet()
                updated.toDomain(participantIds)
            }
        }

    // --- Funciones de base de datos ---

    private suspend fun <T> ejecutarTransaccionEnBaseDeDatos(bloque: suspend () -> T): T =
        database.ejecutarEnTransaccion(bloque)

    private fun leerPlanesEnBaseDeDatos(userId: String): Flow<List<PlanSalida>> =
        bookingDao.observePlanesConParticipantesDelUsuario(userId)
            .map { planes -> planes.map { it.toDomain() } }

    private fun leerReservasEnBaseDeDatos(userId: String): Flow<List<Reservation>> =
        bookingDao.observeReservasConParticipantesDelUsuario(userId)
            .map { reservas -> reservas.map { it.toDomain() } }

    private suspend fun existeUsuarioEnBaseDeDatos(userId: String): Boolean =
        userDao.getUsuarioById(userId) != null

    private suspend fun obtenerEventoEnBaseDeDatos(eventId: String): EventoEntity? =
        eventDao.getEventoById(eventId)

    private suspend fun obtenerPlanEnBaseDeDatos(planId: String): PlanEntity? =
        bookingDao.getPlanById(planId)

    private suspend fun obtenerParticipantesDePlanEnBaseDeDatos(planId: String): List<PlanParticipanteEntity> =
        bookingDao.getParticipantesByPlanId(planId)

    private suspend fun guardarPlanEnBaseDeDatos(plan: PlanEntity, creador: PlanParticipanteEntity) {
        cloud?.crearPlanConCreador(plan.id, plan.creadorId, plan.eventoId, plan.titulo, creador.asistencia.name)
        bookingDao.insertPlanAbort(plan)
        bookingDao.insertPlanParticipanteAbort(creador)
    }

    private suspend fun guardarParticipanteEnBaseDeDatos(participante: PlanParticipanteEntity) {
        bookingDao.insertPlanParticipanteAbort(participante)
    }

    private suspend fun actualizarAsistenciaEnBaseDeDatos(participante: PlanParticipanteEntity) {
        bookingDao.insertPlanParticipante(participante)
    }

    private suspend fun contarReservasActivasDePlanEnBaseDeDatos(planId: String): Int =
        bookingDao.countActiveReservasByPlanId(planId)

    private suspend fun obtenerParticipantesActivosDeEventoEnBaseDeDatos(eventoId: String): List<String> =
        bookingDao.getActiveParticipantIdsByEventId(eventoId)

    private suspend fun obtenerReservaEnBaseDeDatos(reservationId: String): ReservaEntity? =
        bookingDao.getReservaById(reservationId)

    private suspend fun obtenerParticipantesDeReservaEnBaseDeDatos(
        reservationId: String
    ): List<ReservaParticipanteEntity> = bookingDao.getParticipantesByReservaId(reservationId)

    private suspend fun guardarReservaEnBaseDeDatos(
        reserva: ReservaEntity,
        participantes: List<ReservaParticipanteEntity>
    ) {
        bookingDao.createReservaConParticipantes(reserva, participantes)
    }

    private suspend fun actualizarReservaEnBaseDeDatos(reserva: ReservaEntity) {
        bookingDao.updateReserva(reserva)
    }
}
