package com.example.pulzy

import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.InMemorySocialRepository
import com.example.pulzy.model.ConnectionStatus
import com.example.pulzy.model.InviteStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class SocialRepositoryTest {
    private val users = setOf("ana", "beto", "cami")
    private fun repo() = InMemorySocialRepository({ it in users })

    @Test fun groupInvitationsHaveUniqueIdsAndRequireRecipient() = runBlocking {
        val repo = repo()
        val group = repo.createGroup("ana", "Música")
        val invite = repo.invite("ana", group.id, "beto")
        expectFailure { repo.invite("ana", group.id, "beto") }
        expectFailure { repo.respondInvite("cami", invite.id, true) }
        assertEquals(InviteStatus.ACCEPTED, repo.respondInvite("beto", invite.id, true).status)
        assertTrue(repo.myGroups("beto").any { it.id == group.id })
        expectFailure { repo.respondInvite("beto", invite.id, false) }
        expectFailure { repo.invite("ana", group.id, "beto") }
        assertNotEquals(group.id, invite.id)
    }

    @Test fun chatOnlyWorksForAcceptedUnblockedConnection() = runBlocking {
        val repo = repo()
        val connection = repo.requestConnection("ana", "beto")
        expectFailure { repo.sendMessage("ana", connection.id, "Hola") }
        expectFailure { repo.acceptConnection("ana", connection.id) }
        assertEquals(ConnectionStatus.ACCEPTED, repo.acceptConnection("beto", connection.id).status)
        val message = repo.sendMessage("ana", connection.id, "Hola")
        assertEquals("Hola", repo.conversation("beto", connection.id).single().text)
        assertEquals("ana", message.senderId)
        expectFailure { repo.sendMessage("cami", connection.id, "Intrusión") }
        repo.blockConnection("beto", connection.id)
        expectFailure { repo.sendMessage("ana", connection.id, "Otra vez") }
        expectFailure { repo.requestConnection("beto", "ana") }
    }

    @Test fun momentsAndCommentsValidateContent() = runBlocking {
        val repo = repo()
        expectFailure { repo.postMoment("ana", " ") }
        val moment = repo.postMoment("ana", "En el concierto")
        val comment = repo.comment("beto", moment.id, "¡Vamos!")
        assertNotEquals(moment.id, comment.id)
        assertEquals(moment.id, comment.momentId)
        expectFailure { repo.comment("cami", moment.id, "") }
        expectFailure { repo.comment("cami", "inexistente", "Hola") }
        expectFailure { repo.postMoment("desconocido", "Hola") }
    }

    private suspend fun expectFailure(block: suspend () -> Unit) {
        try { block(); fail("Se esperaba rechazo") } catch (_: ExpectedFailure) {}
    }
}
