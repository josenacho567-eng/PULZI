package com.example.pulzy

import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.InMemoryBookingRepository
import com.example.pulzy.data.InMemoryEventRepository
import com.example.pulzy.data.InMemoryPaymentRepository
import com.example.pulzy.model.ReservationStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.util.Date

class PaymentRepositoryTest {
    private data class Fixture(
        val bookings: InMemoryBookingRepository,
        val payments: InMemoryPaymentRepository,
        val reservationId: String
    )
    private suspend fun fixture(clock: () -> Date = { Date() }): Fixture {
        val events = InMemoryEventRepository()
        val event = events.createEvent("u", "Pago", "Música", Date(System.currentTimeMillis() + 86_400_000L),
            "Centro", "", null, 2, 1000)
        val bookings = InMemoryBookingRepository(events, clock)
        val plan = bookings.createPlan("u", event.id, "Plan")
        val reservation = bookings.reserve("u", plan.id)
        return Fixture(bookings, InMemoryPaymentRepository(bookings, clock), reservation.id)
    }

    @Test fun partialAndFullPaymentsConfirmReservationAndIssueReceipts() = runBlocking {
        val f = fixture()
        val a = f.payments.register("u", f.reservationId, "ref-a", 400)
        assertEquals(ReservationStatus.PENDING, f.bookings.state.value.reservations.single().status)
        val receipt = f.payments.confirm("u", a.id)
        assertEquals(a.id, receipt.paymentId)
        assertEquals(400, f.bookings.state.value.reservations.single().paidCents)
        assertEquals(ReservationStatus.PENDING, f.bookings.state.value.reservations.single().status)
        val b = f.payments.register("u", f.reservationId, "ref-b", 600)
        f.payments.confirm("u", b.id)
        assertEquals(ReservationStatus.CONFIRMED, f.bookings.state.value.reservations.single().status)
        assertEquals(2, f.payments.state.value.receipts.size)
        expectFailure { f.payments.register("u", f.reservationId, "ref-c", 1) }
    }

    @Test fun rejectsExcessDuplicateAndRejectedPaymentCanBeReplaced() = runBlocking {
        val f = fixture()
        val a = f.payments.register("u", f.reservationId, "Referencia", 700)
        expectFailure { f.payments.register("u", f.reservationId, "referencia", 100) }
        expectFailure { f.payments.register("u", f.reservationId, "otra", 400) }
        f.payments.reject("u", a.id)
        val b = f.payments.register("u", f.reservationId, "nueva", 1000)
        assertNotEquals(a.id, b.id)
        expectFailure { f.payments.confirm("other", b.id) }
    }

    @Test fun expiredOrCanceledReservationCannotBePaid() = runBlocking {
        var now = Date()
        val f = fixture { now }
        val registered = f.payments.register("u", f.reservationId, "ref", 1000)
        now = Date(f.bookings.state.value.reservations.single().expiresAt.time)
        expectFailure { f.payments.confirm("u", registered.id) }
        expectFailure { f.payments.register("u", f.reservationId, "next", 1) }
        val g = fixture()
        g.bookings.cancel("u", g.reservationId)
        expectFailure { g.payments.register("u", g.reservationId, "canceled", 100) }
    }

    private suspend fun expectFailure(block: suspend () -> Unit) {
        try { block(); fail("Se esperaba rechazo") } catch (_: ExpectedFailure) {}
    }
}
