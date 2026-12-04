package com.example.pulzy.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.local.PulziDatabase
import com.example.pulzy.data.local.entities.EventoEntity
import com.example.pulzy.data.local.entities.UsuarioEntity
import com.example.pulzy.model.Attendance
import com.example.pulzy.model.ReservationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

@RunWith(AndroidJUnit4::class)
class RoomBookingRepositoryTest {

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

    private suspend fun insertUser(email: String, name: String): UsuarioEntity {
        val user = UsuarioEntity(correo = email, nombre = name, universidad = "UPB")
        db.userDao().insertUsuario(user)
        return user
    }

    private suspend fun insertFutureEvent(
        creatorId: String,
        capacity: Int = 2,
        priceCents: Int = 0,
        closed: Boolean = false,
        offsetMs: Long = 86_400_000L
    ): EventoEntity {
        val event = EventoEntity(
            titulo = "Concierto UPB",
            organizador = "Comunidad PULZI",
            fechaMillis = System.currentTimeMillis() + offsetMs,
            lugar = "Centro",
            creadorId = creatorId,
            cupo = capacity,
            precioCentavos = priceCents,
            inscripcionCerrada = closed
        )
        db.eventDao().insertEvento(event)
        return event
    }

    @Test
    fun createsPlanRespondsAndConfirmsFreeReservation() = runBlocking {
        val owner = insertUser("owner@pulzi.app", "Ana")
        val friend = insertUser("friend@pulzi.app", "Beto")
        val event = insertFutureEvent(owner.id, capacity = 2, priceCents = 0)
        val repo = RoomBookingRepository(db)

        val plan = repo.createPlan(owner.id, event.id, "Vamos juntos")
        assertEquals(Attendance.INVITED, repo.addParticipant(owner.id, plan.id, friend.id).participants[friend.id])
        expectFailure { repo.addParticipant(owner.id, plan.id, friend.id) }
        expectFailure { repo.addParticipant(friend.id, plan.id, owner.id) }

        repo.respond(friend.id, plan.id, true)
        val reservation = repo.reserve(owner.id, plan.id)
        assertEquals(setOf(owner.id, friend.id), reservation.participantIds)
        assertEquals(ReservationStatus.CONFIRMED, reservation.status)

        // Cannot reserve twice or change attendance after reserving
        expectFailure { repo.reserve(owner.id, plan.id) }
        expectFailure { repo.respond(friend.id, plan.id, false) }
    }

    @Test
    fun capacityDuplicateAndCancellationReleaseSeats() = runBlocking {
        val u1 = insertUser("a@pulzi.app", "A")
        val u2 = insertUser("b@pulzi.app", "B")
        val event = insertFutureEvent(u1.id, capacity = 1, priceCents = 500)
        val repo = RoomBookingRepository(db)

        val first = repo.createPlan(u1.id, event.id, "Plan A")
        val reservation = repo.reserve(u1.id, first.id)
        assertEquals(ReservationStatus.PENDING, reservation.status)

        val second = repo.createPlan(u2.id, event.id, "Plan B")
        expectFailure { repo.reserve(u2.id, second.id) }

        // Only creator can cancel
        expectFailure { repo.cancel(u2.id, reservation.id) }
        val canceled = repo.cancel(u1.id, reservation.id)
        assertEquals(ReservationStatus.CANCELED, canceled.status)
        expectFailure { repo.cancel(u1.id, reservation.id) }

        // Seat freed after cancellation
        val secondRes = repo.reserve(u2.id, second.id)
        assertEquals(ReservationStatus.PENDING, secondRes.status)
    }

    @Test
    fun closedPastAndRepeatedParticipantRejectedWithoutSavingPartialData() = runBlocking {
        val u1 = insertUser("u1@pulzi.app", "U1")
        val u2 = insertUser("u2@pulzi.app", "U2")
        val event = insertFutureEvent(u1.id, capacity = 5, priceCents = 0)
        val repo = RoomBookingRepository(db)

        val one = repo.createPlan(u1.id, event.id, "Plan 1")
        repo.reserve(u1.id, one.id)

        val two = repo.createPlan(u2.id, event.id, "Plan 2")
        repo.addParticipant(u2.id, two.id, u1.id)
        repo.respond(u1.id, two.id, true)
        expectFailure { repo.reserve(u2.id, two.id) }
        assertEquals(0, db.bookingDao().countActiveReservasByPlanId(two.id))

        // Closed event rejected
        db.eventDao().updateEvento(event.copy(inscripcionCerrada = true))
        val three = repo.createPlan(u2.id, event.id, "Plan 3")
        expectFailure { repo.reserve(u2.id, three.id) }

        // Past event rejected
        val pastEvent = insertFutureEvent(u1.id, capacity = 5, priceCents = 0, offsetMs = 10_000L)
        val clock = { Date(pastEvent.fechaMillis) }
        val pastRepo = RoomBookingRepository(db, now = clock)
        val pastPlan = pastRepo.createPlan(u1.id, pastEvent.id, "Pasado")
        expectFailure { pastRepo.reserve(u1.id, pastPlan.id) }
    }

    @Test
    fun concurrentReserveCannotExceedCapacityOrCreateDuplicateActiveReservation() = runBlocking {
        val u1 = insertUser("c1@pulzi.app", "C1")
        val u2 = insertUser("c2@pulzi.app", "C2")
        val event = insertFutureEvent(u1.id, capacity = 1, priceCents = 1000)
        val repo = RoomBookingRepository(db)

        val plan1 = repo.createPlan(u1.id, event.id, "Plan 1")
        val plan2 = repo.createPlan(u2.id, event.id, "Plan 2")

        // Two simultaneous attempts competing for the single seat
        val results = listOf(
            async(Dispatchers.IO) { runCatching { repo.reserve(u1.id, plan1.id) } },
            async(Dispatchers.IO) { runCatching { repo.reserve(u2.id, plan2.id) } }
        ).awaitAll()

        val successes = results.count { it.isSuccess }
        val failures = results.count { it.exceptionOrNull() is ExpectedFailure }
        assertEquals(1, successes)
        assertEquals(1, failures)
        assertEquals(1, db.bookingDao().getActiveParticipantIdsByEventId(event.id).size)

        // Two simultaneous attempts on the same plan cannot create two active reservations
        val event2 = insertFutureEvent(u1.id, capacity = 10, priceCents = 500)
        val planSame = repo.createPlan(u1.id, event2.id, "Plan Único")
        val samePlanResults = listOf(
            async(Dispatchers.IO) { runCatching { repo.reserve(u1.id, planSame.id) } },
            async(Dispatchers.IO) { runCatching { repo.reserve(u1.id, planSame.id) } }
        ).awaitAll()

        assertEquals(1, samePlanResults.count { it.isSuccess })
        assertEquals(1, samePlanResults.count { it.exceptionOrNull() is ExpectedFailure })
        assertEquals(1, db.bookingDao().countActiveReservasByPlanId(planSame.id))
    }

    @Test
    fun eachUserOnlySeesTheirOwnPlansAndReservations() = runBlocking {
        val ana = insertUser("ana@pulzi.app", "Ana")
        val beto = insertUser("beto@pulzi.app", "Beto")
        val cami = insertUser("cami@pulzi.app", "Cami")
        val event = insertFutureEvent(ana.id, capacity = 10, priceCents = 0)
        val repo = RoomBookingRepository(db)

        val planAB = repo.createPlan(ana.id, event.id, "Plan Ana y Beto")
        repo.addParticipant(ana.id, planAB.id, beto.id)
        repo.respond(beto.id, planAB.id, true)
        val resAB = repo.reserve(ana.id, planAB.id)

        val planC = repo.createPlan(cami.id, event.id, "Plan Cami")
        val resC = repo.reserve(cami.id, planC.id)

        assertEquals(listOf(planAB.id), repo.observarPlanesDelUsuario(ana.id).first().map { it.id })
        assertEquals(listOf(planAB.id), repo.observarPlanesDelUsuario(beto.id).first().map { it.id })
        assertEquals(listOf(planC.id), repo.observarPlanesDelUsuario(cami.id).first().map { it.id })

        assertEquals(listOf(resAB.id), repo.observarReservasDelUsuario(ana.id).first().map { it.id })
        assertEquals(listOf(resAB.id), repo.observarReservasDelUsuario(beto.id).first().map { it.id })
        assertEquals(listOf(resC.id), repo.observarReservasDelUsuario(cami.id).first().map { it.id })

        assertTrue(repo.observarPlanesDelUsuario("").first().isEmpty())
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
