package com.example.pulzy.data

import com.example.pulzy.model.Payment
import com.example.pulzy.model.PaymentReceipt
import com.example.pulzy.model.PaymentStatus
import com.example.pulzy.model.ReservationStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import java.util.Date
import java.util.UUID

data class PaymentStoreState(
    val payments: List<Payment> = emptyList(),
    val receipts: List<PaymentReceipt> = emptyList()
)

interface PaymentQueryRepository {
    fun observarPagosDelUsuario(userId: String): Flow<List<Payment>>
    fun observarComprobantesDelUsuario(userId: String): Flow<List<PaymentReceipt>>
}

interface PaymentCommandRepository {
    suspend fun register(payerId: String, reservationId: String, reference: String, amountCents: Int): Payment
    suspend fun confirm(actorId: String, paymentId: String): PaymentReceipt
    suspend fun reject(actorId: String, paymentId: String): Payment
}

interface PaymentRepository : PaymentQueryRepository, PaymentCommandRepository

class InMemoryPaymentRepository(
    private val bookings: InMemoryBookingRepository,
    private val now: () -> Date = { Date() }
) : PaymentRepository {
    private val mutable = MutableStateFlow(PaymentStoreState())
    val state: StateFlow<PaymentStoreState> = mutable

    override fun observarPagosDelUsuario(userId: String): Flow<List<Payment>> =
        mutable.map { store -> store.payments.filter { it.payerId == userId } }

    override fun observarComprobantesDelUsuario(userId: String): Flow<List<PaymentReceipt>> =
        mutable.map { store ->
            val userPaymentIds = store.payments.filter { it.payerId == userId }.map { it.id }.toSet()
            store.receipts.filter { it.paymentId in userPaymentIds }
        }

    override suspend fun register(payerId: String, reservationId: String, reference: String, amountCents: Int): Payment {
        val reservation = bookings.state.value.reservations.firstOrNull { it.id == reservationId }
            ?: throw ExpectedFailure("No se encontró la reserva.")
        if (payerId !in reservation.participantIds) throw ExpectedFailure("No participas en esta reserva.")
        if (reservation.status != ReservationStatus.PENDING || !reservation.expiresAt.after(now())) {
            throw ExpectedFailure("La reserva está vencida o no admite pagos.")
        }
        val ref = reference.trim()
        if (ref.isBlank()) throw ExpectedFailure("Introduce la referencia del pago.")
        if (mutable.value.payments.any { it.reference.equals(ref, ignoreCase = true) }) {
            throw ExpectedFailure("La referencia de pago ya existe.")
        }
        val committed = mutable.value.payments.filter {
            it.reservationId == reservationId && it.status == PaymentStatus.REGISTERED
        }.sumOf { it.amountCents }
        val remaining = reservation.totalCents - reservation.paidCents - committed
        if (amountCents <= 0 || amountCents > remaining) throw ExpectedFailure("El pago supera el importe pendiente.")
        val payment = Payment(UUID.randomUUID().toString(), reservationId, payerId, ref, amountCents)
        mutable.value = mutable.value.copy(payments = mutable.value.payments + payment)
        return payment
    }

    override suspend fun confirm(actorId: String, paymentId: String): PaymentReceipt {
        val payment = find(paymentId)
        if (payment.payerId != actorId) throw ExpectedFailure("No tienes permiso para confirmar este pago.")
        if (payment.status != PaymentStatus.REGISTERED) throw ExpectedFailure("Este pago ya fue resuelto.")
        val reservation = bookings.state.value.reservations.firstOrNull { it.id == payment.reservationId }
            ?: throw ExpectedFailure("No se encontró la reserva.")
        if (!reservation.expiresAt.after(now())) throw ExpectedFailure("La reserva venció al comenzar el evento.")
        bookings.applyConfirmedPayment(payment.reservationId, payment.amountCents)
        val confirmed = payment.copy(status = PaymentStatus.CONFIRMED)
        val receipt = PaymentReceipt(UUID.randomUUID().toString(), payment.id, payment.reservationId,
            payment.reference, payment.amountCents, now())
        mutable.value = mutable.value.copy(
            payments = mutable.value.payments.map { if (it.id == payment.id) confirmed else it },
            receipts = mutable.value.receipts + receipt
        )
        return receipt
    }

    override suspend fun reject(actorId: String, paymentId: String): Payment {
        val payment = find(paymentId)
        if (payment.payerId != actorId) throw ExpectedFailure("No tienes permiso para rechazar este pago.")
        if (payment.status != PaymentStatus.REGISTERED) throw ExpectedFailure("Este pago ya fue resuelto.")
        val rejected = payment.copy(status = PaymentStatus.REJECTED)
        mutable.value = mutable.value.copy(payments = mutable.value.payments.map {
            if (it.id == payment.id) rejected else it
        })
        return rejected
    }

    private fun find(id: String) = mutable.value.payments.firstOrNull { it.id == id }
        ?: throw ExpectedFailure("No se encontró el pago.")
}
