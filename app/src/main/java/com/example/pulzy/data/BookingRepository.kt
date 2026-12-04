package com.example.pulzy.data

import com.example.pulzy.model.Attendance
import com.example.pulzy.model.PlanSalida
import com.example.pulzy.model.Reservation
import com.example.pulzy.model.ReservationStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import java.util.Date
import java.util.UUID

data class BookingStoreState(
    val plans: List<PlanSalida> = emptyList(),
    val reservations: List<Reservation> = emptyList()
)

interface PlanRepository {
    fun observarPlanesDelUsuario(userId: String): Flow<List<PlanSalida>>
    suspend fun createPlan(creatorId: String, eventId: String, title: String): PlanSalida
    suspend fun addParticipant(actorId: String, planId: String, userId: String): PlanSalida
    suspend fun respond(userId: String, planId: String, attending: Boolean): PlanSalida
}

interface ReservationRepository {
    fun observarReservasDelUsuario(userId: String): Flow<List<Reservation>>
    suspend fun reserve(actorId: String, planId: String): Reservation
    suspend fun cancel(actorId: String, reservationId: String): Reservation
    suspend fun applyConfirmedPayment(reservationId: String, amountCents: Int): Reservation
}

interface BookingRepository : PlanRepository, ReservationRepository

class InMemoryBookingRepository(
    private val events: EventRepository,
    private val now: () -> Date = { Date() }
) : BookingRepository {
    private val mutable = MutableStateFlow(BookingStoreState())
    val state: StateFlow<BookingStoreState> = mutable

    override fun observarPlanesDelUsuario(userId: String): Flow<List<PlanSalida>> =
        mutable.map { store -> store.plans.filter { it.creatorId == userId || userId in it.participants } }

    override fun observarReservasDelUsuario(userId: String): Flow<List<Reservation>> =
        mutable.map { store ->
            val userPlanIds = store.plans
                .filter { it.creatorId == userId || userId in it.participants }
                .map { it.id }
                .toSet()
            store.reservations.filter { it.planId in userPlanIds || userId in it.participantIds }
        }

    override suspend fun createPlan(creatorId: String, eventId: String, title: String): PlanSalida {
        if (creatorId.isBlank()) throw ExpectedFailure("Inicia sesión para crear un plan.")
        if (title.isBlank()) throw ExpectedFailure("Introduce un título para el plan.")
        if (events.state.value.events.none { it.id == eventId }) throw ExpectedFailure("No se encontró el evento.")
        val plan = PlanSalida(UUID.randomUUID().toString(), creatorId, eventId, title.trim(),
            mapOf(creatorId to Attendance.CONFIRMED))
        mutable.value = mutable.value.copy(plans = mutable.value.plans + plan)
        return plan
    }

    override suspend fun addParticipant(actorId: String, planId: String, userId: String): PlanSalida {
        val plan = findPlan(planId)
        if (plan.creatorId != actorId) throw ExpectedFailure("Solo quien creó el plan puede invitar.")
        if (userId.isBlank()) throw ExpectedFailure("Introduce el ID del participante.")
        if (userId in plan.participants) throw ExpectedFailure("Este usuario ya está en el plan.")
        val updated = plan.copy(participants = plan.participants + (userId to Attendance.INVITED))
        replacePlan(updated)
        return updated
    }

    override suspend fun respond(userId: String, planId: String, attending: Boolean): PlanSalida {
        val plan = findPlan(planId)
        if (userId !in plan.participants) throw ExpectedFailure("No tienes una invitación a este plan.")
        if (mutable.value.reservations.any { it.planId == planId && it.status != ReservationStatus.CANCELED }) {
            throw ExpectedFailure("No se puede cambiar asistencia después de reservar.")
        }
        val updated = plan.copy(participants = plan.participants +
            (userId to if (attending) Attendance.CONFIRMED else Attendance.DECLINED))
        replacePlan(updated)
        return updated
    }

    override suspend fun reserve(actorId: String, planId: String): Reservation {
        val plan = findPlan(planId)
        if (plan.creatorId != actorId) throw ExpectedFailure("Solo quien creó el plan puede reservar.")
        val event = events.state.value.events.firstOrNull { it.id == plan.eventId }
            ?: throw ExpectedFailure("No se encontró el evento.")
        if (event.registrationClosed) throw ExpectedFailure("Las inscripciones están cerradas.")
        val start = event.startsAt ?: throw ExpectedFailure("El evento necesita fecha y hora.")
        if (!start.isAfter(now().toInstant())) throw ExpectedFailure("El evento ya comenzó o pasó.")
        val people = plan.participants.filterValues { it == Attendance.CONFIRMED }.keys
        if (people.isEmpty()) throw ExpectedFailure("Confirma al menos un participante.")
        if (mutable.value.reservations.any { it.planId == planId && it.status != ReservationStatus.CANCELED }) {
            throw ExpectedFailure("Este plan ya tiene una reserva activa.")
        }
        val occupied = mutable.value.reservations.filter {
            it.eventId == event.id && it.status != ReservationStatus.CANCELED
        }
        if (occupied.any { it.participantIds.any(people::contains) }) {
            throw ExpectedFailure("Un participante ya tiene reserva para este evento.")
        }
        val taken = occupied.sumOf { it.participantIds.size }
        if (event.capacity - taken < people.size) throw ExpectedFailure("No hay cupos suficientes.")
        val total = try { Math.multiplyExact(event.priceCents, people.size) }
                    catch (_: ArithmeticException) { throw ExpectedFailure("El importe de la reserva es demasiado grande.") }
        val reservation = Reservation(UUID.randomUUID().toString(), plan.id, event.id, people,
            total, expiresAt = Date.from(start),
            status = if (total == 0) ReservationStatus.CONFIRMED else ReservationStatus.PENDING)
        mutable.value = mutable.value.copy(reservations = mutable.value.reservations + reservation)
        return reservation
    }

    override suspend fun cancel(actorId: String, reservationId: String): Reservation {
        val reservation = mutable.value.reservations.firstOrNull { it.id == reservationId }
            ?: throw ExpectedFailure("No se encontró la reserva.")
        val plan = findPlan(reservation.planId)
        if (plan.creatorId != actorId) throw ExpectedFailure("Solo quien creó el plan puede cancelar la reserva.")
        if (reservation.status == ReservationStatus.CANCELED) throw ExpectedFailure("La reserva ya está cancelada.")
        if (!reservation.expiresAt.after(now())) throw ExpectedFailure("El evento ya comenzó; no se puede cancelar la reserva.")
        val updated = reservation.copy(status = ReservationStatus.CANCELED)
        mutable.value = mutable.value.copy(reservations = mutable.value.reservations.map {
            if (it.id == reservationId) updated else it
        })
        return updated
    }

    override suspend fun applyConfirmedPayment(reservationId: String, amountCents: Int): Reservation {
        val reservation = mutable.value.reservations.firstOrNull { it.id == reservationId }
            ?: throw ExpectedFailure("No se encontró la reserva.")
        if (reservation.status != ReservationStatus.PENDING || !reservation.expiresAt.after(now())) {
            throw ExpectedFailure("La reserva está vencida o no admite pagos.")
        }
        if (amountCents <= 0 || amountCents > reservation.totalCents - reservation.paidCents) {
            throw ExpectedFailure("El pago supera el importe pendiente.")
        }
        val paid = reservation.paidCents + amountCents
        val updated = reservation.copy(paidCents = paid,
            status = if (paid == reservation.totalCents) ReservationStatus.CONFIRMED else ReservationStatus.PENDING)
        mutable.value = mutable.value.copy(reservations = mutable.value.reservations.map {
            if (it.id == reservationId) updated else it
        })
        return updated
    }

    private fun findPlan(id: String) = mutable.value.plans.firstOrNull { it.id == id }
        ?: throw ExpectedFailure("No se encontró el plan.")

    private fun replacePlan(plan: PlanSalida) {
        mutable.value = mutable.value.copy(plans = mutable.value.plans.map { if (it.id == plan.id) plan else it })
    }
}
