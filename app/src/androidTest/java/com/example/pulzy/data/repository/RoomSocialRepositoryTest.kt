package com.example.pulzy.data.repository

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.local.PulziDatabase
import com.example.pulzy.data.local.entities.GrupoMiembroEntity
import com.example.pulzy.data.local.entities.UsuarioEntity
import com.example.pulzy.model.ConnectionStatus
import com.example.pulzy.model.InviteStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomSocialRepositoryTest {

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

    @Test
    fun groupInvitationsRequireRecipientAndUpdateAtomically() = runBlocking {
        val ana = insertUser("ana_s@pulzi.app", "Ana")
        val beto = insertUser("beto_s@pulzi.app", "Beto")
        val cami = insertUser("cami_s@pulzi.app", "Cami")
        val repo = RoomSocialRepository(db)

        val group = repo.createGroup(ana.id, "Música")
        val invite = repo.invite(ana.id, group.id, beto.id)
        expectFailure { repo.invite(ana.id, group.id, beto.id) }
        expectFailure { repo.respondInvite(cami.id, invite.id, true) }

        assertEquals(InviteStatus.ACCEPTED, repo.respondInvite(beto.id, invite.id, true).status)
        assertTrue(repo.observarGruposDelUsuario(beto.id).first().any { it.id == group.id })
        assertTrue(repo.observarGruposDelUsuario(cami.id).first().isEmpty())

        expectFailure { repo.respondInvite(beto.id, invite.id, false) }
        expectFailure { repo.invite(ana.id, group.id, beto.id) }
        assertNotEquals(group.id, invite.id)
    }

    @Test
    fun acceptInvitationRollsBackIfMembershipInsertFails() = runBlocking {
        val ana = insertUser("ana_rb@pulzi.app", "Ana")
        val beto = insertUser("beto_rb@pulzi.app", "Beto")
        val repo = RoomSocialRepository(db)

        val group = repo.createGroup(ana.id, "Crew Rollback")
        val invite = repo.invite(ana.id, group.id, beto.id)

        // Pre-insert conflicting membership so step 2 (insertGrupoMiembroAbort) fails AFTER step 1 (updateInvitacionGrupo)
        db.socialDao().insertGrupoMiembro(GrupoMiembroEntity(grupoId = group.id, usuarioId = beto.id))

        try {
            repo.respondInvite(beto.id, invite.id, true)
            fail("Se esperaba fallo de restricción primaria en grupo_miembros")
        } catch (_: SQLiteConstraintException) {
            // esperado: el estado de la invitación debe revertirse a PENDING
        }

        val inviteAfter = db.socialDao().getInvitacionById(invite.id)!!
        assertEquals(InviteStatus.PENDING, inviteAfter.estado)
    }

    @Test
    fun chatRequiresAcceptedConnectionAndBlockingPreservesHistory() = runBlocking {
        val ana = insertUser("ana_c@pulzi.app", "Ana")
        val beto = insertUser("beto_c@pulzi.app", "Beto")
        val cami = insertUser("cami_c@pulzi.app", "Cami")
        val repo = RoomSocialRepository(db)

        val connection = repo.requestConnection(ana.id, beto.id)
        expectFailure { repo.sendMessage(ana.id, connection.id, "Hola") }
        expectFailure { repo.acceptConnection(ana.id, connection.id) }
        assertEquals(ConnectionStatus.ACCEPTED, repo.acceptConnection(beto.id, connection.id).status)

        val message = repo.sendMessage(ana.id, connection.id, "Hola")
        assertEquals("Hola", repo.observarConversacion(beto.id, connection.id).first().single().text)
        assertEquals("ana", ana.nombre.lowercase())
        assertEquals(ana.id, message.senderId)

        // Outsider cannot send messages or view conversation
        expectFailure { repo.sendMessage(cami.id, connection.id, "Intrusión") }
        assertTrue(repo.observarConversacion(cami.id, connection.id).first().isEmpty())
        assertTrue(repo.observarMensajesDelUsuario(cami.id).first().isEmpty())
        assertTrue(repo.observarConexionesDelUsuario(cami.id).first().isEmpty())

        // Blocking uses @Update so existing messages are NOT cascade-deleted
        repo.blockConnection(beto.id, connection.id)
        expectFailure { repo.sendMessage(ana.id, connection.id, "Otra vez") }
        expectFailure { repo.requestConnection(beto.id, ana.id) }
        assertEquals(1, repo.observarConversacion(beto.id, connection.id).first().size)
    }

    @Test
    fun momentsAndCommentsValidateContentAndEachUserOnlySeesOwnSocialData() = runBlocking {
        val ana = insertUser("ana_m@pulzi.app", "Ana")
        val beto = insertUser("beto_m@pulzi.app", "Beto")
        val cami = insertUser("cami_m@pulzi.app", "Cami")
        val dante = insertUser("dante_m@pulzi.app", "Dante")
        val repo = RoomSocialRepository(db)

        expectFailure { repo.postMoment(ana.id, " ") }
        val moment = repo.postMoment(ana.id, "En el concierto")
        val comment = repo.comment(beto.id, moment.id, "¡Vamos!")
        assertNotEquals(moment.id, comment.id)
        assertEquals(moment.id, comment.momentId)
        expectFailure { repo.comment(cami.id, moment.id, "") }
        expectFailure { repo.comment(cami.id, "inexistente", "Hola") }
        expectFailure { repo.postMoment("desconocido", "Hola") }

        // Separate connections and messages
        val connAB = repo.requestConnection(ana.id, beto.id)
        repo.acceptConnection(beto.id, connAB.id)
        repo.sendMessage(ana.id, connAB.id, "Privado AB")

        val connCD = repo.requestConnection(cami.id, dante.id)
        repo.acceptConnection(dante.id, connCD.id)
        repo.sendMessage(cami.id, connCD.id, "Privado CD")

        assertEquals(listOf(connAB.id), repo.observarConexionesDelUsuario(ana.id).first().map { it.id })
        assertEquals(setOf(connAB.id), repo.observarMensajesDelUsuario(ana.id).first().keys)
        assertEquals(listOf(connCD.id), repo.observarConexionesDelUsuario(cami.id).first().map { it.id })
        assertEquals(setOf(connCD.id), repo.observarMensajesDelUsuario(cami.id).first().keys)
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
