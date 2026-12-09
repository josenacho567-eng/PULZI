package com.example.pulzy.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.SocialRepository
import com.example.pulzy.data.local.PulziDatabase
import com.example.pulzy.data.remote.SqliteCloudDataSource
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
    private val now: () -> Date = { Date() },
    private val cloud: SqliteCloudDataSource? = null
) : SocialRepository {

    private suspend fun requireUser(id: String) {
        if (id.isBlank() || !existeUsuarioEnBaseDeDatos(id)) {
            throw ExpectedFailure("No se encontró el usuario.")
        }
    }

    override fun observarGruposDelUsuario(userId: String): Flow<List<SocialGroup>> {
        if (userId.isBlank()) return flowOf(emptyList())
        return leerGruposEnBaseDeDatos(userId)
    }

    override fun observarInvitacionesDelUsuario(userId: String): Flow<List<GroupInvite>> {
        if (userId.isBlank()) return flowOf(emptyList())
        return leerInvitacionesEnBaseDeDatos(userId)
    }

    override fun observarConexionesDelUsuario(userId: String): Flow<List<Connection>> {
        if (userId.isBlank()) return flowOf(emptyList())
        return leerConexionesEnBaseDeDatos(userId)
    }

    override fun observarMensajesDelUsuario(userId: String): Flow<Map<String, List<ChatMessage>>> {
        if (userId.isBlank()) return flowOf(emptyMap())
        return leerMensajesEnBaseDeDatos(userId)
    }

    override fun observarConversacion(userId: String, connectionId: String): Flow<List<ChatMessage>> {
        if (userId.isBlank() || connectionId.isBlank()) return flowOf(emptyList())
        return leerConversacionEnBaseDeDatos(userId, connectionId)
    }

    override fun observarMomentos(): Flow<List<Moment>> = leerMomentosEnBaseDeDatos()

    override fun observarComentarios(): Flow<List<MomentComment>> = leerComentariosEnBaseDeDatos()

    override suspend fun createGroup(actorId: String, name: String): SocialGroup =
        withContext(Dispatchers.IO) {
            ejecutarTransaccionEnBaseDeDatos {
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

                guardarGrupoEnBaseDeDatos(grupo, creadorMiembro)
                grupo.toDomain(setOf(actorId))
            }
        }

    override suspend fun invite(actorId: String, groupId: String, recipientId: String): GroupInvite =
        withContext(Dispatchers.IO) {
            ejecutarTransaccionEnBaseDeDatos {
                val cleanRecipient = recipientId.trim()
                requireUser(cleanRecipient)
                val group = obtenerGrupoEnBaseDeDatos(groupId)
                    ?: throw ExpectedFailure("No se encontró el grupo.")
                if (group.creadorId != actorId) {
                    throw ExpectedFailure("Solo quien creó el grupo puede invitar.")
                }

                val members = obtenerMiembrosDeGrupoEnBaseDeDatos(groupId)
                if (cleanRecipient in members) {
                    throw ExpectedFailure("El usuario ya pertenece al grupo.")
                }
                if (contarInvitacionesPendientesEnBaseDeDatos(groupId, cleanRecipient) > 0) {
                    throw ExpectedFailure("Ya hay una invitación pendiente para este usuario.")
                }

                val invite = InvitacionGrupoEntity(
                    id = UUID.randomUUID().toString(),
                    grupoId = groupId,
                    destinatarioId = cleanRecipient,
                    estado = InviteStatus.PENDING
                )
                guardarInvitacionEnBaseDeDatos(invite)
                invite.toDomain()
            }
        }

    override suspend fun respondInvite(actorId: String, inviteId: String, accept: Boolean): GroupInvite =
        withContext(Dispatchers.IO) {
            ejecutarTransaccionEnBaseDeDatos {
                val invite = obtenerInvitacionEnBaseDeDatos(inviteId)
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
                if (accept) cloud?.aceptarInvitacionGrupo(invite.id, actorId)
                actualizarInvitacionEnBaseDeDatos(updated)

                if (accept) {
                    if (obtenerGrupoEnBaseDeDatos(invite.grupoId) == null) {
                        throw ExpectedFailure("No se encontró el grupo.")
                    }
                    guardarMiembroEnBaseDeDatos(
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
            ejecutarTransaccionEnBaseDeDatos {
                val cleanRecipient = recipientId.trim()
                requireUser(actorId)
                requireUser(cleanRecipient)
                if (actorId == cleanRecipient) {
                    throw ExpectedFailure("No puedes conectarte contigo mismo.")
                }
                if (obtenerConexionEntreEnBaseDeDatos(actorId, cleanRecipient) != null) {
                    throw ExpectedFailure("Ya existe una solicitud o conexión entre estos usuarios.")
                }

                val entity = ConexionEntity(
                    id = UUID.randomUUID().toString(),
                    solicitanteId = actorId,
                    destinatarioId = cleanRecipient,
                    estado = ConnectionStatus.PENDING
                )
                try {
                    guardarConexionEnBaseDeDatos(entity)
                } catch (_: SQLiteConstraintException) {
                    throw ExpectedFailure("Ya existe una solicitud o conexión entre estos usuarios.")
                }
                entity.toDomain()
            }
        }

    override suspend fun acceptConnection(actorId: String, connectionId: String): Connection =
        withContext(Dispatchers.IO) {
            ejecutarTransaccionEnBaseDeDatos {
                val connection = obtenerConexionPorIdEnBaseDeDatos(connectionId)
                    ?: throw ExpectedFailure("No se encontró la conexión.")
                if (connection.destinatarioId != actorId) {
                    throw ExpectedFailure("Solo el destinatario puede aceptar.")
                }
                if (connection.estado != ConnectionStatus.PENDING) {
                    throw ExpectedFailure("La conexión no está pendiente.")
                }

                val accepted = connection.copy(estado = ConnectionStatus.ACCEPTED)
                actualizarConexionEnBaseDeDatos(accepted)
                accepted.toDomain()
            }
        }

    override suspend fun blockConnection(actorId: String, connectionId: String): Connection =
        withContext(Dispatchers.IO) {
            ejecutarTransaccionEnBaseDeDatos {
                val connection = obtenerConexionPorIdEnBaseDeDatos(connectionId)
                    ?: throw ExpectedFailure("No se encontró la conexión.")
                if (actorId != connection.solicitanteId && actorId != connection.destinatarioId) {
                    throw ExpectedFailure("No perteneces a esta conexión.")
                }
                if (connection.estado == ConnectionStatus.BLOCKED) {
                    throw ExpectedFailure("La conexión ya está bloqueada.")
                }

                val blocked = connection.copy(estado = ConnectionStatus.BLOCKED)
                actualizarConexionEnBaseDeDatos(blocked)
                blocked.toDomain()
            }
        }

    override suspend fun sendMessage(actorId: String, connectionId: String, text: String): ChatMessage =
        withContext(Dispatchers.IO) {
            ejecutarTransaccionEnBaseDeDatos {
                val connection = obtenerConexionPorIdEnBaseDeDatos(connectionId)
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
                guardarMensajeEnBaseDeDatos(message)
                message.toDomain()
            }
        }

    override suspend fun postMoment(actorId: String, text: String): Moment =
        withContext(Dispatchers.IO) {
            ejecutarTransaccionEnBaseDeDatos {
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
                guardarMomentoEnBaseDeDatos(momento)
                momento.toDomain()
            }
        }

    override suspend fun comment(actorId: String, momentId: String, text: String): MomentComment =
        withContext(Dispatchers.IO) {
            ejecutarTransaccionEnBaseDeDatos {
                requireUser(actorId)
                if (!existeMomentoEnBaseDeDatos(momentId)) {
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
                guardarComentarioEnBaseDeDatos(comentario)
                comentario.toDomain()
            }
        }

    // --- Funciones de base de datos ---

    private suspend fun <T> ejecutarTransaccionEnBaseDeDatos(bloque: suspend () -> T): T =
        database.ejecutarEnTransaccion(bloque)

    private suspend fun existeUsuarioEnBaseDeDatos(userId: String): Boolean =
        userDao.getUsuarioById(userId) != null

    private fun leerGruposEnBaseDeDatos(userId: String): Flow<List<SocialGroup>> =
        socialDao.observeGruposConMiembrosDelUsuario(userId)
            .map { grupos -> grupos.map { it.toDomain() } }

    private fun leerInvitacionesEnBaseDeDatos(userId: String): Flow<List<GroupInvite>> =
        socialDao.observeInvitacionesDelUsuario(userId)
            .map { invitaciones -> invitaciones.map { it.toDomain() } }

    private fun leerConexionesEnBaseDeDatos(userId: String): Flow<List<Connection>> =
        socialDao.observeConexionesDelUsuario(userId)
            .map { conexiones -> conexiones.map { it.toDomain() } }

    private fun leerMensajesEnBaseDeDatos(userId: String): Flow<Map<String, List<ChatMessage>>> =
        socialDao.observeMensajesDelUsuario(userId)
            .map { mensajes -> mensajes.map { it.toDomain() }.groupBy { it.connectionId } }

    private fun leerConversacionEnBaseDeDatos(userId: String, connectionId: String): Flow<List<ChatMessage>> =
        socialDao.observeConversacionDelUsuario(userId, connectionId)
            .map { mensajes -> mensajes.map { it.toDomain() } }

    private fun leerMomentosEnBaseDeDatos(): Flow<List<Moment>> =
        socialDao.observeMomentosOrdenados().map { momentos -> momentos.map { it.toDomain() } }

    private fun leerComentariosEnBaseDeDatos(): Flow<List<MomentComment>> =
        socialDao.observeTodosComentarios().map { comentarios -> comentarios.map { it.toDomain() } }

    private suspend fun obtenerGrupoEnBaseDeDatos(groupId: String): GrupoEntity? =
        socialDao.getGrupoById(groupId)

    private suspend fun obtenerMiembrosDeGrupoEnBaseDeDatos(groupId: String): List<String> =
        socialDao.getMiembrosByGrupoId(groupId)

    private suspend fun contarInvitacionesPendientesEnBaseDeDatos(groupId: String, recipientId: String): Int =
        socialDao.countPendingInvitacion(groupId, recipientId)

    private suspend fun obtenerInvitacionEnBaseDeDatos(inviteId: String): InvitacionGrupoEntity? =
        socialDao.getInvitacionById(inviteId)

    private suspend fun guardarGrupoEnBaseDeDatos(grupo: GrupoEntity, creador: GrupoMiembroEntity) {
        cloud?.crearGrupoConCreador(grupo.id, grupo.nombre, grupo.creadorId)
        socialDao.insertGrupoAbort(grupo)
        socialDao.insertGrupoMiembroAbort(creador)
    }

    private suspend fun guardarInvitacionEnBaseDeDatos(invitacion: InvitacionGrupoEntity) {
        socialDao.insertInvitacionGrupoAbort(invitacion)
    }

    private suspend fun actualizarInvitacionEnBaseDeDatos(invitacion: InvitacionGrupoEntity) {
        socialDao.updateInvitacionGrupo(invitacion)
    }

    private suspend fun guardarMiembroEnBaseDeDatos(miembro: GrupoMiembroEntity) {
        socialDao.insertGrupoMiembroAbort(miembro)
    }

    private suspend fun obtenerConexionEntreEnBaseDeDatos(u1: String, u2: String): ConexionEntity? =
        socialDao.getConexionEntre(u1, u2)

    private suspend fun obtenerConexionPorIdEnBaseDeDatos(connectionId: String): ConexionEntity? =
        socialDao.getConexionById(connectionId)

    private suspend fun guardarConexionEnBaseDeDatos(conexion: ConexionEntity) {
        socialDao.insertConexionAbort(conexion)
    }

    private suspend fun actualizarConexionEnBaseDeDatos(conexion: ConexionEntity) {
        socialDao.updateConexion(conexion)
    }

    private suspend fun guardarMensajeEnBaseDeDatos(mensaje: MensajeEntity) {
        socialDao.insertMensajeAbort(mensaje)
    }

    private suspend fun guardarMomentoEnBaseDeDatos(momento: MomentoEntity) {
        socialDao.insertMomentoAbort(momento)
    }

    private suspend fun existeMomentoEnBaseDeDatos(momentId: String): Boolean =
        socialDao.getMomentoById(momentId) != null

    private suspend fun guardarComentarioEnBaseDeDatos(comentario: ComentarioEntity) {
        socialDao.insertComentarioAbort(comentario)
    }
}
