package com.example.pulzy.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.PaymentRepository
import com.example.pulzy.data.local.PulziDatabase
import com.example.pulzy.data.local.dao.BookingDao
import com.example.pulzy.data.local.dao.PaymentDao
import com.example.pulzy.data.local.entities.ComprobanteEntity
import com.example.pulzy.data.local.entities.PagoEntity
import com.example.pulzy.data.local.mappers.toDomain
import com.example.pulzy.model.Payment
import com.example.pulzy.model.PaymentReceipt
import com.example.pulzy.model.PaymentStatus
import com.example.pulzy.model.ReservationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.UUID

class RoomPaymentRepository(
    private val database: PulziDatabase,
    private val paymentDao: PaymentDao = database.paymentDao(),
    private val bookingDao: BookingDao = database.bookingDao(),
    private val now: () -> Date = { Date() }
) : PaymentRepository {

    override fun observarPagosDelUsuario(userId: String): Flow<List<Payment>> {
        if (userId.isBlank()) return flowOf(emptyList())
        return paymentDao.observePagosDelUsuario(userId)
            .map { pagos -> pagos.map { it.toDomain() } }
    }

    override fun observarComprobantesDelUsuario(userId: String): Flow<List<PaymentReceipt>> {
        if (userId.isBlank()) return flowOf(emptyList())
        return paymentDao.observeComprobantesDelUsuario(userId)
            .map { comprobantes -> comprobantes.map { it.toDomain() } }
    }

    override suspend fun register(
        payerId: String,
        reservationId: String,
        reference: String,
        amountCents: Int
    ): Payment = withContext(Dispatchers.IO) {
        database.ejecutarEnTransaccion {
            val reserva = bookingDao.getReservaById(reservationId)
                ?: throw ExpectedFailure("No se encontró la reserva.")
            val participantIds = bookingDao.getParticipantesByReservaId(reservationId)
                .map { it.usuarioId }
                .toSet()
            if (payerId !in participantIds) {
                throw ExpectedFailure("No participas en esta reserva.")
            }
            if (reserva.estado != ReservationStatus.PENDING || !Date(reserva.expiraEnMillis).after(now())) {
                throw ExpectedFailure("La reserva está vencida o no admite pagos.")
            }

            val ref = reference.trim()
            if (ref.isBlank()) {
                throw ExpectedFailure("Introduce la referencia del pago.")
            }
            if (paymentDao.getPagoByReferencia(ref) != null) {
                throw ExpectedFailure("La referencia de pago ya existe.")
            }

            val committed = paymentDao.sumRegisteredAmountByReservaId(reservationId)
            val remaining = reserva.totalCentavos - reserva.pagadoCentavos - committed
            if (amountCents <= 0 || amountCents > remaining) {
                throw ExpectedFailure("El pago supera el importe pendiente.")
            }

            val pagoEntity = PagoEntity(
                id = UUID.randomUUID().toString(),
                reservaId = reservationId,
                pagadorId = payerId,
                referencia = ref,
                montoCentavos = amountCents,
                estado = PaymentStatus.REGISTERED
            )

            try {
                paymentDao.insertPago(pagoEntity)
            } catch (_: SQLiteConstraintException) {
                throw ExpectedFailure("La referencia de pago ya existe.")
            }

            pagoEntity.toDomain()
        }
    }

    override suspend fun confirm(actorId: String, paymentId: String): PaymentReceipt =
        withContext(Dispatchers.IO) {
            database.ejecutarEnTransaccion {
                val pago = paymentDao.getPagoById(paymentId)
                    ?: throw ExpectedFailure("No se encontró el pago.")
                if (pago.pagadorId != actorId) {
                    throw ExpectedFailure("No tienes permiso para confirmar este pago.")
                }
                if (pago.estado != PaymentStatus.REGISTERED) {
                    throw ExpectedFailure("Este pago ya fue resuelto.")
                }

                val reserva = bookingDao.getReservaById(pago.reservaId)
                    ?: throw ExpectedFailure("No se encontró la reserva.")
                val ahora = now()
                if (!Date(reserva.expiraEnMillis).after(ahora)) {
                    throw ExpectedFailure("La reserva venció al comenzar el evento.")
                }
                if (reserva.estado != ReservationStatus.PENDING) {
                    throw ExpectedFailure("La reserva está vencida o no admite pagos.")
                }
                if (pago.montoCentavos <= 0 || pago.montoCentavos > reserva.totalCentavos - reserva.pagadoCentavos) {
                    throw ExpectedFailure("El pago supera el importe pendiente.")
                }

                val newPaid = reserva.pagadoCentavos + pago.montoCentavos
                val updatedReserva = reserva.copy(
                    pagadoCentavos = newPaid,
                    estado = if (newPaid == reserva.totalCentavos) {
                        ReservationStatus.CONFIRMED
                    } else {
                        ReservationStatus.PENDING
                    }
                )
                val updatedPago = pago.copy(estado = PaymentStatus.CONFIRMED)
                val comprobante = ComprobanteEntity(
                    id = UUID.randomUUID().toString(),
                    pagoId = pago.id,
                    reservaId = pago.reservaId,
                    referencia = pago.referencia,
                    montoCentavos = pago.montoCentavos,
                    emitidoEnMillis = ahora.time
                )

                bookingDao.updateReserva(updatedReserva)
                paymentDao.updatePago(updatedPago)
                paymentDao.insertComprobante(comprobante)

                comprobante.toDomain()
            }
        }

    override suspend fun reject(actorId: String, paymentId: String): Payment =
        withContext(Dispatchers.IO) {
            database.ejecutarEnTransaccion {
                val pago = paymentDao.getPagoById(paymentId)
                    ?: throw ExpectedFailure("No se encontró el pago.")
                if (pago.pagadorId != actorId) {
                    throw ExpectedFailure("No tienes permiso para rechazar este pago.")
                }
                if (pago.estado != PaymentStatus.REGISTERED) {
                    throw ExpectedFailure("Este pago ya fue resuelto.")
                }

                val rejected = pago.copy(estado = PaymentStatus.REJECTED)
                paymentDao.updatePago(rejected)
                rejected.toDomain()
            }
        }
}
