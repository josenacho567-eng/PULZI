package com.example.pulzy.data.repository

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.local.PulziDatabase
import com.example.pulzy.data.local.entities.ComprobanteEntity
import com.example.pulzy.data.local.entities.EventoEntity
import com.example.pulzy.data.local.entities.UsuarioEntity
import com.example.pulzy.model.PaymentStatus
import com.example.pulzy.model.ReservationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

@RunWith(AndroidJUnit4::class)
class RoomPaymentRepositoryTest {

    private lateinit var db: PulziDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PulziDatabase::class.java).build()
    }

    @After
    fun teardown() {
        db.close()
    }

    private suspend fun createFixture(
        clock: () -> Date = { Date() },
        priceCents: Int = 1000
    ): Triple<UsuarioEntity, String, Pair<RoomBookingRepository, RoomPaymentRepository>> {
        val user = UsuarioEntity(correo = "u_${System.nanoTime()}@pulzi.app", nombre = "Ana", universidad = "UPB")
        db.userDao().insertUsuario(user)
        val event = EventoEntity(
            titulo = "Concierto Pago",
            organizador = "UPB",
            fechaMillis = System.currentTimeMillis() + 86_400_000L,
            lugar = "Centro",
            creadorId = user.id,
            cupo = 4,
            precioCentavos = priceCents
        )
        db.eventDao().insertEvento(event)
        val bookings = RoomBookingRepository(db, now = clock)
        val payments = RoomPaymentRepository(db, now = clock)
        val plan = bookings.createPlan(user.id, event.id, "Plan Pago")
        val reservation = bookings.reserve(user.id, plan.id)
        return Triple(user, reservation.id, bookings to payments)
    }

    @Test
    fun partialAndFullPaymentsConfirmReservationAndIssueReceipts() = runBlocking {
        val (user, reservationId, repos) = createFixture()
        val (bookings, payments) = repos

        val a = payments.register(user.id, reservationId, "ref-a", 400)
        assertEquals(ReservationStatus.PENDING, bookings.observarReservasDelUsuario(user.id).first().single().status)

        val receiptA = payments.confirm(user.id, a.id)
        assertEquals(a.id, receiptA.paymentId)
        val afterA = bookings.observarReservasDelUsuario(user.id).first().single()
        assertEquals(400, afterA.paidCents)
        assertEquals(ReservationStatus.PENDING, afterA.status)

        val b = payments.register(user.id, reservationId, "ref-b", 600)
        payments.confirm(user.id, b.id)

        val afterB = bookings.observarReservasDelUsuario(user.id).first().single()
        assertEquals(1000, afterB.paidCents)
        assertEquals(ReservationStatus.CONFIRMED, afterB.status)
        assertEquals(2, payments.observarComprobantesDelUsuario(user.id).first().size)

        expectFailure { payments.register(user.id, reservationId, "ref-c", 1) }
    }

    @Test
    fun rejectsExcessDuplicateAndRejectedPaymentCanBeReplaced() = runBlocking {
        val (user, reservationId, repos) = createFixture()
        val (_, payments) = repos
        val other = UsuarioEntity(correo = "other@pulzi.app", nombre = "Otro", universidad = "UPB")
        db.userDao().insertUsuario(other)

        val a = payments.register(user.id, reservationId, "Referencia", 700)
        expectFailure { payments.register(user.id, reservationId, "referencia", 100) }
        expectFailure { payments.register(user.id, reservationId, "otra", 400) }

        payments.reject(user.id, a.id)
        val b = payments.register(user.id, reservationId, "nueva", 1000)
        assertNotEquals(a.id, b.id)
        expectFailure { payments.confirm(other.id, b.id) }
    }

    @Test
    fun expiredOrCanceledReservationCannotBePaid() = runBlocking {
        var now = Date()
        val (user, reservationId, repos) = createFixture(clock = { now })
        val (bookings, payments) = repos

        val registered = payments.register(user.id, reservationId, "ref-exp", 1000)
        val expiresAt = bookings.observarReservasDelUsuario(user.id).first().single().expiresAt
        now = Date(expiresAt.time)

        expectFailure { payments.confirm(user.id, registered.id) }
        expectFailure { payments.register(user.id, reservationId, "next", 1) }

        // Ensure nothing was saved on failed confirmation
        assertEquals(PaymentStatus.REGISTERED, db.paymentDao().getPagoById(registered.id)?.estado)
        assertEquals(0, db.bookingDao().getReservaById(reservationId)?.pagadoCentavos)
        assertNull(db.paymentDao().getComprobanteByPagoId(registered.id))

        val (user2, resId2, repos2) = createFixture()
        repos2.first.cancel(user2.id, resId2)
        expectFailure { repos2.second.register(user2.id, resId2, "canceled", 100) }
    }

    @Test
    fun confirmRollsBackAllThreeStepsIfReceiptInsertionFails() = runBlocking {
        val (user, reservationId, repos) = createFixture()
        val (_, payments) = repos

        val pago = payments.register(user.id, reservationId, "REF-ROLLBACK", 1000)

        // Pre-insert a conflicting receipt with the same pago_id so step 3 (insertComprobante)
        // throws SQLiteConstraintException AFTER step 1 (updateReserva) and step 2 (updatePago).
        db.paymentDao().insertComprobante(
            ComprobanteEntity(
                pagoId = pago.id,
                reservaId = reservationId,
                referencia = "CONFLICT",
                montoCentavos = 1000,
                emitidoEnMillis = System.currentTimeMillis()
            )
        )

        try {
            payments.confirm(user.id, pago.id)
            fail("Se esperaba fallo por restricción única en comprobante")
        } catch (_: SQLiteConstraintException) {
            // esperado: toda la transacción debe revertirse
        }

        // Verify rollback: neither reserva nor pago was modified!
        val reservaAfter = db.bookingDao().getReservaById(reservationId)!!
        val pagoAfter = db.paymentDao().getPagoById(pago.id)!!
        assertEquals(0, reservaAfter.pagadoCentavos)
        assertEquals(ReservationStatus.PENDING, reservaAfter.estado)
        assertEquals(PaymentStatus.REGISTERED, pagoAfter.estado)
    }

    @Test
    fun concurrentPaymentsCannotExceedPendingAmount() = runBlocking {
        val (user, reservationId, repos) = createFixture(priceCents = 1000)
        val (_, payments) = repos

        // Two simultaneous registrations of 600 cents each on a 1000-cent reservation
        val regResults = listOf(
            async(Dispatchers.IO) { runCatching { payments.register(user.id, reservationId, "REF-1", 600) } },
            async(Dispatchers.IO) { runCatching { payments.register(user.id, reservationId, "REF-2", 600) } }
        ).awaitAll()

        assertEquals(1, regResults.count { it.isSuccess })
        assertEquals(1, regResults.count { it.exceptionOrNull() is ExpectedFailure })

        val winner = regResults.first { it.isSuccess }.getOrThrow()

        // Two simultaneous confirmations of the same payment
        val confirmResults = listOf(
            async(Dispatchers.IO) { runCatching { payments.confirm(user.id, winner.id) } },
            async(Dispatchers.IO) { runCatching { payments.confirm(user.id, winner.id) } }
        ).awaitAll()

        assertEquals(1, confirmResults.count { it.isSuccess })
        assertEquals(1, confirmResults.count { it.exceptionOrNull() is ExpectedFailure })

        val reserva = db.bookingDao().getReservaById(reservationId)!!
        assertEquals(600, reserva.pagadoCentavos)
        assertEquals(1, payments.observarComprobantesDelUsuario(user.id).first().size)
    }

    @Test
    fun eachUserOnlySeesTheirOwnPaymentsAndReceipts() = runBlocking {
        val ana = UsuarioEntity(correo = "ana_p@pulzi.app", nombre = "Ana", universidad = "UPB")
        val beto = UsuarioEntity(correo = "beto_p@pulzi.app", nombre = "Beto", universidad = "UPB")
        val cami = UsuarioEntity(correo = "cami_p@pulzi.app", nombre = "Cami", universidad = "UPB")
        db.userDao().insertUsuario(ana)
        db.userDao().insertUsuario(beto)
        db.userDao().insertUsuario(cami)

        val event = EventoEntity(
            titulo = "Festival",
            organizador = "UPB",
            fechaMillis = System.currentTimeMillis() + 86_400_000L,
            lugar = "Campus",
            creadorId = ana.id,
            cupo = 10,
            precioCentavos = 500
        )
        db.eventDao().insertEvento(event)

        val bookings = RoomBookingRepository(db)
        val payments = RoomPaymentRepository(db)

        val plan = bookings.createPlan(ana.id, event.id, "Plan Compartido")
        bookings.addParticipant(ana.id, plan.id, beto.id)
        bookings.respond(beto.id, plan.id, true)
        val reserva = bookings.reserve(ana.id, plan.id) // total = 1000

        val pagoAna = payments.register(ana.id, reserva.id, "ANA-500", 500)
        val recAna = payments.confirm(ana.id, pagoAna.id)
        val pagoBeto = payments.register(beto.id, reserva.id, "BETO-500", 500)
        val recBeto = payments.confirm(beto.id, pagoBeto.id)

        assertEquals(listOf(pagoAna.id), payments.observarPagosDelUsuario(ana.id).first().map { it.id })
        assertEquals(listOf(recAna.id), payments.observarComprobantesDelUsuario(ana.id).first().map { it.id })

        assertEquals(listOf(pagoBeto.id), payments.observarPagosDelUsuario(beto.id).first().map { it.id })
        assertEquals(listOf(recBeto.id), payments.observarComprobantesDelUsuario(beto.id).first().map { it.id })

        assertTrue(payments.observarPagosDelUsuario(cami.id).first().isEmpty())
        assertTrue(payments.observarComprobantesDelUsuario(cami.id).first().isEmpty())
    }

    private suspend fun expectFailure(block: suspend () -> Unit) {
        try {
            block()
            fail("Se esperaba rechazo ExpectedFailure")
        } catch (_: ExpectedFailure) {
            // esperado
        }
    }
}
