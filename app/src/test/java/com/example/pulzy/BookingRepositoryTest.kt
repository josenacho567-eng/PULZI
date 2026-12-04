package com.example.pulzy

import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.InMemoryBookingRepository
import com.example.pulzy.data.InMemoryEventRepository
import com.example.pulzy.model.Attendance
import com.example.pulzy.model.ReservationStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.util.Date

class BookingRepositoryTest {
    private suspend fun event(repo: InMemoryEventRepository, capacity: Int = 2, price: Int = 0) =
        repo.createEvent("owner", "Encuentro", "Música", Date(System.currentTimeMillis() + 86_400_000L),
            "Centro", "", null, capacity, price)

    @Test fun createsPlanRespondsAndConfirmsFreeReservation() = runBlocking {
        val events = InMemoryEventRepository()
        val e = event(events)
        val bookings = InMemoryBookingRepository(events)
        val plan = bookings.createPlan("owner", e.id, "Vamos")
        assertEquals(Attendance.INVITED, bookings.addParticipant("owner", plan.id, "friend").participants["friend"])
        expectFailure { bookings.addParticipant("owner", plan.id, "friend") }
        bookings.respond("friend", plan.id, true)
        val reservation = bookings.reserve("owner", plan.id)
        assertEquals(setOf("owner", "friend"), reservation.participantIds)
        assertEquals(ReservationStatus.CONFIRMED, reservation.status)
        expectFailure { bookings.reserve("owner", plan.id) }
    }

    @Test fun capacityDuplicateAndCancellation() = runBlocking {
        val events = InMemoryEventRepository()
        val e = event(events, capacity = 1, price = 500)
        val bookings = InMemoryBookingRepository(events)
        val first = bookings.createPlan("a", e.id, "A")
        val reservation = bookings.reserve("a", first.id)
        assertEquals(ReservationStatus.PENDING, reservation.status)
        val second = bookings.createPlan("b", e.id, "B")
        expectFailure { bookings.reserve("b", second.id) }
        bookings.cancel("a", reservation.id)
        assertEquals(ReservationStatus.PENDING, bookings.reserve("b", second.id).status)
    }

    @Test fun closedPastAndRepeatedParticipantRejected() = runBlocking {
        val events = InMemoryEventRepository()
        val e = event(events)
        val bookings = InMemoryBookingRepository(events)
        val one = bookings.createPlan("a", e.id, "A")
        bookings.reserve("a", one.id)
        val two = bookings.createPlan("b", e.id, "B")
        bookings.addParticipant("b", two.id, "a")
        bookings.respond("a", two.id, true)
        expectFailure { bookings.reserve("b", two.id) }
        events.closeRegistration("owner", e.id)
        expectFailure { bookings.reserve("b", two.id) }
        val futureEvents = InMemoryEventRepository()
        val later = event(futureEvents)
        val clock = { Date.from(requireNotNull(later.startsAt)) }
        val laterBookings = InMemoryBookingRepository(futureEvents, clock)
        val plan = laterBookings.createPlan("c", later.id, "C")
        expectFailure { laterBookings.reserve("c", plan.id) }
    }

    private suspend fun expectFailure(block: suspend () -> Unit) {
        try { block(); fail("Se esperaba rechazo") } catch (_: ExpectedFailure) {}
    }
}
