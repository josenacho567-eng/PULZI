package com.example.pulzy.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.PaymentRepository
import com.example.pulzy.data.local.PulziDatabase
import com.example.pulzy.data.remote.SqliteCloudDataSource
import com.example.pulzy.data.local.dao.BookingDao
import com.example.pulzy.data.local.dao.PaymentDao
import com.example.pulzy.data.local.entities.ComprobanteEntity
import com.example.pulzy.data.local.entities.PagoEntity
import com.example.pulzy.data.local.entities.ReservaEntity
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
    private val now: () -> Date = { Date() },
    private val cloud: SqliteCloudDataSource? = null
) : PaymentRepository {

    override fun observarPagosDelUsuario(userId: String): Flow<List<Payment>> {
        if (userId.isBlank()) return flowOf(emptyList())
        return leerPagosEnBaseDeDatos(userId)
    }

    override fun observarComprobantesDelUsuario(userId: String): Flow<List<PaymentReceipt>> {
        if (userId.isBlank()) return flowOf(emptyList())
        return leerComprobantesEnBaseDeDatos(userId)
    }

    override suspend fun register(
        payerId: String,
        reservationId: String,
        reference: String,
        amountCents: Int
    ): Payment = withContext(Dispatchers.IO) {
        ejecutarTransaccionEnBaseDeDatos {
            val reserva = obtenerReservaEnBaseDeDatos(reservationId)
                ?: throw ExpectedFailure("No se encontró la reserva.")
            val participantIds = obtenerParticipantesDeReservaEnBaseDeDatos(reservationId)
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
            if (obtenerPagoPorReferenciaEnBaseDeDatos(ref) != null) {
                throw ExpectedFailure("La referencia de pago ya existe.")
            }

            val committed = sumarMontoRegistradoEnBaseDeDatos(reservationId)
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
                guardarPagoEnBaseDeDatos(pagoEntity)
            } catch (_: SQLiteConstraintException) {
                throw ExpectedFailure("La referencia de pago ya existe.")
            }

            pagoEntity.toDomain()
        }
    }

    override suspend fun confirm(actorId: String, paymentId: String): PaymentReceipt =
        withContext(Dispatchers.IO) {
            ejecutarTransaccionEnBaseDeDatos {
                val pago = obtenerPagoPorIdEnBaseDeDatos(paymentId)
                    ?: throw ExpectedFailure("No se encontró el pago.")
                if (pago.pagadorId != actorId) {
                    throw ExpectedFailure("No tienes permiso para confirmar este pago.")
                }
                if (pago.estado != PaymentStatus.REGISTERED) {
                    throw ExpectedFailure("Este pago ya fue resuelto.")
                }

                val reserva = obtenerReservaEnBaseDeDatos(pago.reservaId)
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

                confirmarPagoEnBaseDeDatos(updatedReserva, updatedPago, comprobante)
                comprobante.toDomain()
            }
        }

    override suspend fun reject(actorId: String, paymentId: String): Payment =
        withContext(Dispatchers.IO) {
            ejecutarTransaccionEnBaseDeDatos {
                val pago = obtenerPagoPorIdEnBaseDeDatos(paymentId)
                    ?: throw ExpectedFailure("No se encontró el pago.")
                if (pago.pagadorId != actorId) {
                    throw ExpectedFailure("No tienes permiso para rechazar este pago.")
                }
                if (pago.estado != PaymentStatus.REGISTERED) {
                    throw ExpectedFailure("Este pago ya fue resuelto.")
                }

                val rejected = pago.copy(estado = PaymentStatus.REJECTED)
                actualizarPagoEnBaseDeDatos(rejected)
                rejected.toDomain()
            }
        }

    // --- Funciones de base de datos ---

    private suspend fun <T> ejecutarTransaccionEnBaseDeDatos(bloque: suspend () -> T): T =
        database.ejecutarEnTransaccion(bloque)

    private fun leerPagosEnBaseDeDatos(userId: String): Flow<List<Payment>> =
        paymentDao.observePagosDelUsuario(userId)
            .map { pagos -> pagos.map { it.toDomain() } }

    private fun leerComprobantesEnBaseDeDatos(userId: String): Flow<List<PaymentReceipt>> =
        paymentDao.observeComprobantesDelUsuario(userId)
            .map { comprobantes -> comprobantes.map { it.toDomain() } }

    private suspend fun obtenerReservaEnBaseDeDatos(reservationId: String): ReservaEntity? =
        bookingDao.getReservaById(reservationId)

    private suspend fun obtenerParticipantesDeReservaEnBaseDeDatos(reservationId: String): Set<String> =
        bookingDao.getParticipantesByReservaId(reservationId).map { it.usuarioId }.toSet()

    private suspend fun obtenerPagoPorIdEnBaseDeDatos(paymentId: String): PagoEntity? =
        paymentDao.getPagoById(paymentId)

    private suspend fun obtenerPagoPorReferenciaEnBaseDeDatos(reference: String): PagoEntity? =
        paymentDao.getPagoByReferencia(reference)

    private suspend fun sumarMontoRegistradoEnBaseDeDatos(reservationId: String): Int =
        paymentDao.sumRegisteredAmountByReservaId(reservationId)

    private suspend fun guardarPagoEnBaseDeDatos(pago: PagoEntity) {
        paymentDao.insertPago(pago)
    }

    private suspend fun actualizarPagoEnBaseDeDatos(pago: PagoEntity) {
        paymentDao.updatePago(pago)
    }

    private suspend fun confirmarPagoEnBaseDeDatos(
        reservaActualizada: ReservaEntity,
        pagoActualizado: PagoEntity,
        comprobante: ComprobanteEntity
    ) {
        cloud?.confirmarPagoConComprobante(
            pagoActualizado.id, reservaActualizada.id, reservaActualizada.estado.name,
            comprobante.id, comprobante.emitidoEnMillis
        )
        bookingDao.updateReserva(reservaActualizada)
        paymentDao.updatePago(pagoActualizado)
        paymentDao.insertComprobante(comprobante)
    }
}
