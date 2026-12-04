package com.example.pulzy.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.SocialRepository
import com.example.pulzy.data.local.PulziDatabase
import com.example.pulzy.data.local.dao.SocialDao
import com.example.pulzy.data.local.dao.UserDao
import com.example.pulzy.data.local.entities.ComentarioEntity
import com.example.pulzy.data.local.entities.ConexionEntity
import com.example.pulzy.data.local.entities.GrupoEntity
import com.example.pulzy.data.local.entities.GrupoMiembroEntity
import com.example.pulzy.data.local.entities.InvitacionGrupoEntity
import com.example.pulzy.data.local.entities.MensajeEntity
import com.example.pulzy.data.local.entities.MomentoEntity
import com.example.pulzy.data.local.mappers.toDomain
import com.example.pulzy.model.ChatMessage
import com.example.pulzy.model.Connection
import com.example.pulzy.model.ConnectionStatus
import com.example.pulzy.model.GroupInvite
import com.example.pulzy.model.InviteStatus
import com.example.pulzy.model.Moment
import com.example.pulzy.model.MomentComment
import com.example.pulzy.model.SocialGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.UUID

class RoomSocialRepository(
    private val database: PulziDatabase,
    private val socialDao: SocialDao = database.socialDao(),
    private val userDao: UserDao = database.userDao(),
    private val now: () -> Date = { Date() }
) : SocialRepository {

    private suspend fun requireUser(id: String) {
        if (id.isBlank() || userDao.getUsuarioById(id) == null) {
            throw ExpectedFailure("No se encontró el usuario.")
        }
    }

    override fun observarGruposDelUsuario(userId: String): Flow<List<SocialGroup>> {
        if (userId.isBlank()) return flowOf(emptyList())
        return socialDao.observeGruposConMiembrosDelUsuario(userId)
            .map { grupos -> grupos.map { it.toDomain() } }
    }

    override fun observarInvitacionesDelUsuario(userId: String): Flow<List<GroupInvite>> {
        if (userId.isBlank()) return flowOf(emptyList())
        return socialDao.observeInvitacionesDelUsuario(userId)
            .map { invitaciones -> invitaciones.map { it.toDomain() } }
    }

    override fun observarConexionesDelUsuario(userId: String): Flow<List<Connection>> {
        if (userId.isBlank()) return flowOf(emptyList())
        return socialDao.observeConexionesDelUsuario(userId)
            .map { conexiones -> conexiones.map { it.toDomain() } }
    }

    override fun observarMensajesDelUsuario(userId: String): Flow<Map<String, List<ChatMessage>>> {
        if (userId.isBlank()) return flowOf(emptyMap())
        return socialDao.observeMensajesDelUsuario(userId)
            .map { mensajes -> mensajes.map { it.toDomain() }.groupBy { it.connectionId } }
    }

    override fun observarConversacion(userId: String, connectionId: String): Flow<List<ChatMessage>> {
        if (userId.isBlank() || connectionId.isBlank()) return flowOf(emptyList())
        return socialDao.observeConversacionDelUsuario(userId, connectionId)
            .map { mensajes -> mensajes.map { it.toDomain() } }
    }

    override fun observarMomentos(): Flow<List<Moment>> =
        socialDao.observeMomentosOrdenados().map { momentos -> momentos.map { it.toDomain() } }

    override fun observarComentarios(): Flow<List<MomentComment>> =
        socialDao.observeTodosComentarios().map { comentarios -> comentarios.map { it.toDomain() } }

    override suspend fun createGroup(actorId: String, name: String): SocialGroup =
        withContext(Dispatchers.IO) {
            database.ejecutarEnTransaccion {
                requireUser(actorId)
                if (name.isBlank()) throw ExpectedFailure("Introduce un nombre para el grupo.")

                val grupo = GrupoEntity(
                    id = UUID.randomUUID().toString(),
                    nombre = name.trim(),
                    creadorId = actorId
                )
                val creadorMiembro = GrupoMiembroEntity(
                    grupoId = grupo.id,
                    usuarioId = actorId
                )

                socialDao.insertGrupoAbort(grupo)
                socialDao.insertGrupoMiembroAbort(creadorMiembro)

                grupo.toDomain(setOf(actorId))
            }
        }

    override suspend fun invite(actorId: String, groupId: String, recipientId: String): GroupInvite =
        withContext(Dispatchers.IO) {
            database.ejecutarEnTransaccion {
                val cleanRecipient = recipientId.trim()
                requireUser(cleanRecipient)
                val group = socialDao.getGrupoById(groupId)
                    ?: throw ExpectedFailure("No se encontró el grupo.")
                if (group.creadorId != actorId) {
                    throw ExpectedFailure("Solo quien creó el grupo puede invitar.")
                }

                val members = socialDao.getMiembrosByGrupoId(groupId)
                if (cleanRecipient in members) {
                    throw ExpectedFailure("El usuario ya pertenece al grupo.")
                }
                if (socialDao.countPendingInvitacion(groupId, cleanRecipient) > 0) {
                    throw ExpectedFailure("Ya hay una invitación pendiente para este usuario.")
                }

                val invite = InvitacionGrupoEntity(
                    id = UUID.randomUUID().toString(),
                    grupoId = groupId,
                    destinatarioId = cleanRecipient,
                    estado = InviteStatus.PENDING
                )
                socialDao.insertInvitacionGrupoAbort(invite)
                invite.toDomain()
            }
        }

    override suspend fun respondInvite(actorId: String, inviteId: String, accept: Boolean): GroupInvite =
        withContext(Dispatchers.IO) {
            database.ejecutarEnTransaccion {
                val invite = socialDao.getInvitacionById(inviteId)
                    ?: throw ExpectedFailure("No se encontró la invitación.")
                if (invite.destinatarioId != actorId) {
                    throw ExpectedFailure("No puedes responder esta invitación.")
                }
                if (invite.estado != InviteStatus.PENDING) {
                    throw ExpectedFailure("La invitación ya fue resuelta.")
                }

                val updated = invite.copy(
                    estado = if (accept) InviteStatus.ACCEPTED else InviteStatus.DECLINED
                )
                socialDao.updateInvitacionGrupo(updated)

                if (accept) {
                    if (socialDao.getGrupoById(invite.grupoId) == null) {
                        throw ExpectedFailure("No se encontró el grupo.")
                    }
                    socialDao.insertGrupoMiembroAbort(
                        GrupoMiembroEntity(
                            grupoId = invite.grupoId,
                            usuarioId = actorId
                        )
                    )
                }

                updated.toDomain()
            }
        }

    override suspend fun requestConnection(actorId: String, recipientId: String): Connection =
        withContext(Dispatchers.IO) {
            database.ejecutarEnTransaccion {
                val cleanRecipient = recipientId.trim()
                requireUser(actorId)
                requireUser(cleanRecipient)
                if (actorId == cleanRecipient) {
                    throw ExpectedFailure("No puedes conectarte contigo mismo.")
                }
                if (socialDao.getConexionEntre(actorId, cleanRecipient) != null) {
                    throw ExpectedFailure("Ya existe una solicitud o conexión entre estos usuarios.")
                }

                val entity = ConexionEntity(
                    id = UUID.randomUUID().toString(),
                    solicitanteId = actorId,
                    destinatarioId = cleanRecipient,
                    estado = ConnectionStatus.PENDING
                )
                try {
                    socialDao.insertConexionAbort(entity)
                } catch (_: SQLiteConstraintException) {
                    throw ExpectedFailure("Ya existe una solicitud o conexión entre estos usuarios.")
                }
                entity.toDomain()
            }
        }

    override suspend fun acceptConnection(actorId: String, connectionId: String): Connection =
        withContext(Dispatchers.IO) {
            database.ejecutarEnTransaccion {
                val connection = socialDao.getConexionById(connectionId)
                    ?: throw ExpectedFailure("No se encontró la conexión.")
                if (connection.destinatarioId != actorId) {
                    throw ExpectedFailure("Solo el destinatario puede aceptar.")
                }
                if (connection.estado != ConnectionStatus.PENDING) {
                    throw ExpectedFailure("La conexión no está pendiente.")
                }

                val accepted = connection.copy(estado = ConnectionStatus.ACCEPTED)
                socialDao.updateConexion(accepted)
                accepted.toDomain()
            }
        }

    override suspend fun blockConnection(actorId: String, connectionId: String): Connection =
        withContext(Dispatchers.IO) {
            database.ejecutarEnTransaccion {
                val connection = socialDao.getConexionById(connectionId)
                    ?: throw ExpectedFailure("No se encontró la conexión.")
                if (actorId != connection.solicitanteId && actorId != connection.destinatarioId) {
                    throw ExpectedFailure("No perteneces a esta conexión.")
                }
                if (connection.estado == ConnectionStatus.BLOCKED) {
                    throw ExpectedFailure("La conexión ya está bloqueada.")
                }

                val blocked = connection.copy(estado = ConnectionStatus.BLOCKED)
                socialDao.updateConexion(blocked)
                blocked.toDomain()
            }
        }

    override suspend fun sendMessage(actorId: String, connectionId: String, text: String): ChatMessage =
        withContext(Dispatchers.IO) {
            database.ejecutarEnTransaccion {
                val connection = socialDao.getConexionById(connectionId)
                    ?: throw ExpectedFailure("No se encontró la conexión.")
                if (actorId != connection.solicitanteId && actorId != connection.destinatarioId) {
                    throw ExpectedFailure("No perteneces a esta conexión.")
                }
                if (connection.estado != ConnectionStatus.ACCEPTED) {
                    throw ExpectedFailure("Solo puedes chatear con una conexión aceptada y no bloqueada.")
                }
                if (text.isBlank()) {
                    throw ExpectedFailure("Escribe un mensaje.")
                }

                val message = MensajeEntity(
                    id = UUID.randomUUID().toString(),
                    conexionId = connectionId,
                    emisorId = actorId,
                    texto = text.trim(),
                    enviadoEnMillis = now().time
                )
                socialDao.insertMensajeAbort(message)
                message.toDomain()
            }
        }

    override suspend fun postMoment(actorId: String, text: String): Moment =
        withContext(Dispatchers.IO) {
            database.ejecutarEnTransaccion {
                requireUser(actorId)
                if (text.isBlank()) {
                    throw ExpectedFailure("Escribe algo para publicar el momento.")
                }

                val momento = MomentoEntity(
                    id = UUID.randomUUID().toString(),
                    autorId = actorId,
                    texto = text.trim(),
                    creadoEnMillis = now().time
                )
                socialDao.insertMomentoAbort(momento)
                momento.toDomain()
            }
        }

    override suspend fun comment(actorId: String, momentId: String, text: String): MomentComment =
        withContext(Dispatchers.IO) {
            database.ejecutarEnTransaccion {
                requireUser(actorId)
                if (socialDao.getMomentoById(momentId) == null) {
                    throw ExpectedFailure("No se encontró el momento.")
                }
                if (text.isBlank()) {
                    throw ExpectedFailure("Escribe un comentario.")
                }

                val comentario = ComentarioEntity(
                    id = UUID.randomUUID().toString(),
                    momentoId = momentId,
                    autorId = actorId,
                    texto = text.trim(),
                    creadoEnMillis = now().time
                )
                socialDao.insertComentarioAbort(comentario)
                comentario.toDomain()
            }
        }
}
