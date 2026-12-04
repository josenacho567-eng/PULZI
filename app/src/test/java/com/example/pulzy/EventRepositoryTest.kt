package com.example.pulzy

import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.InMemoryEventRepository
import com.example.pulzy.model.VenueRole
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.util.Date

class EventRepositoryTest {
    private fun future() = Date(System.currentTimeMillis() + 86_400_000L)
    private suspend fun create(repo: InMemoryEventRepository, actor: String, venueId: String?, capacity: Int = 20, price: Int = 0) =
        repo.createEvent(actor, "Concierto", "Música", future(), "La Paz", "En vivo", venueId, capacity, price)

    @Test fun creatorAndActiveVenueAccessCanManage() = runBlocking {
        val repo = InMemoryEventRepository()
        val venue = repo.createEstablishment("owner", "Teatro", "Centro")
        expectFailure { create(repo, "outsider", venue.id) }
        repo.setAccess("owner", venue.id, "manager", VenueRole.MANAGER, true)
        val event = create(repo, "manager", venue.id)
        assertTrue(repo.canManage("manager", event))
        assertFalse(repo.canManage("outsider", event))
        repo.setAccess("owner", venue.id, "manager", VenueRole.MANAGER, false)
        assertTrue(repo.canManage("manager", event)) // creador del evento
        expectFailure { create(repo, "manager", venue.id) }
        repo.setAccess("owner", venue.id, "admin", VenueRole.ADMIN, true)
        assertTrue(repo.canManage("admin", event))
        repo.setAccess("owner", venue.id, "temporary", VenueRole.MANAGER, true)
        assertTrue(repo.canManage("temporary", event))
        repo.setAccess("owner", venue.id, "temporary", VenueRole.MANAGER, false)
        assertFalse(repo.canManage("temporary", event))
        expectFailure { repo.closeRegistration("temporary", event.id) }
        assertTrue(repo.closeRegistration("admin", event.id).registrationClosed)
        expectFailure { repo.closeRegistration("outsider", event.id) }
    }

    @Test fun rejectsInvalidEventAndKeepsUniqueIds() = runBlocking {
        val repo = InMemoryEventRepository()
        val a = create(repo, "u", null)
        val b = create(repo, "u", null)
        assertNotEquals(a.id, b.id)
        expectFailure { create(repo, "u", null, -1) }
        expectFailure { create(repo, "u", null, price = -1) }
        expectFailure {
            repo.createEvent("u", "Pasado", "Música", Date(0), "La Paz", "", null, 1, 0)
        }
    }

    @Test fun searchAndSavedEventsArePerUser() = runBlocking {
        val repo = InMemoryEventRepository()
        val event = create(repo, "u", null)
        assertTrue(repo.search("concierto", "Música", "u").any { it.id == event.id })
        assertTrue(repo.search("concierto", "Deportes", "u").isEmpty())
        repo.save("u", event.id)
        assertEquals(listOf(event.id), repo.search("", "★ Guardados", "u").map { it.id })
        assertTrue(repo.search("", "★ Guardados", "other").isEmpty())
        repo.save("u", event.id)
        assertTrue(repo.search("", "★ Guardados", "u").isEmpty())
    }

    private suspend fun expectFailure(block: suspend () -> Unit) {
        try { block(); fail("Se esperaba rechazo") } catch (_: ExpectedFailure) {}
    }
}
