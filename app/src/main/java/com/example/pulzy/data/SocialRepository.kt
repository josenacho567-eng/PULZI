package com.example.pulzy.data

import com.example.pulzy.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Date
import java.util.UUID

data class SocialStoreState(
    val groups: List<SocialGroup> = emptyList(),
    val invitations: List<GroupInvite> = emptyList(),
    val connections: List<Connection> = emptyList(),
    val messages: List<ChatMessage> = emptyList(),
    val moments: List<Moment> = emptyList(),
    val comments: List<MomentComment> = emptyList()
)

interface SocialRepository {
    val state: StateFlow<SocialStoreState>
    suspend fun createGroup(actorId: String, name: String): SocialGroup
    suspend fun invite(actorId: String, groupId: String, recipientId: String): GroupInvite
    suspend fun respondInvite(actorId: String, inviteId: String, accept: Boolean): GroupInvite
    suspend fun requestConnection(actorId: String, recipientId: String): Connection
    suspend fun acceptConnection(actorId: String, connectionId: String): Connection
    suspend fun blockConnection(actorId: String, connectionId: String): Connection
    suspend fun sendMessage(actorId: String, connectionId: String, text: String): ChatMessage
    suspend fun postMoment(actorId: String, text: String): Moment
    suspend fun comment(actorId: String, momentId: String, text: String): MomentComment
    fun myGroups(userId: String): List<SocialGroup>
    fun myInvitations(userId: String): List<GroupInvite>
    fun myConnections(userId: String): List<Connection>
    fun conversation(userId: String, connectionId: String): List<ChatMessage>
}

class InMemorySocialRepository(
    private val userExists: suspend (String) -> Boolean,
    private val now: () -> Date = { Date() }
) : SocialRepository {
    private val mutable = MutableStateFlow(SocialStoreState())
    override val state: StateFlow<SocialStoreState> = mutable
    private suspend fun requireUser(id: String) {
        if (id.isBlank() || !userExists(id)) throw ExpectedFailure("No se encontró el usuario.")
    }

    override suspend fun createGroup(actorId: String, name: String): SocialGroup {
        requireUser(actorId)
        if (name.isBlank()) throw ExpectedFailure("Introduce un nombre para el grupo.")
        val group = SocialGroup(UUID.randomUUID().toString(), name.trim(), actorId, setOf(actorId))
        mutable.value = mutable.value.copy(groups = mutable.value.groups + group)
        return group
    }

    override suspend fun invite(actorId: String, groupId: String, recipientId: String): GroupInvite {
        requireUser(recipientId)
        val group = mutable.value.groups.firstOrNull { it.id == groupId }
            ?: throw ExpectedFailure("No se encontró el grupo.")
        if (group.creatorId != actorId) throw ExpectedFailure("Solo quien creó el grupo puede invitar.")
        if (recipientId in group.memberIds) throw ExpectedFailure("El usuario ya pertenece al grupo.")
        if (mutable.value.invitations.any { it.groupId == groupId && it.recipientId == recipientId && it.status == InviteStatus.PENDING }) {
            throw ExpectedFailure("Ya hay una invitación pendiente para este usuario.")
        }
        val invite = GroupInvite(UUID.randomUUID().toString(), groupId, recipientId)
        mutable.value = mutable.value.copy(invitations = mutable.value.invitations + invite)
        return invite
    }

    override suspend fun respondInvite(actorId: String, inviteId: String, accept: Boolean): GroupInvite {
        val invite = mutable.value.invitations.firstOrNull { it.id == inviteId }
            ?: throw ExpectedFailure("No se encontró la invitación.")
        if (invite.recipientId != actorId) throw ExpectedFailure("No puedes responder esta invitación.")
        if (invite.status != InviteStatus.PENDING) throw ExpectedFailure("La invitación ya fue resuelta.")
        val updated = invite.copy(status = if (accept) InviteStatus.ACCEPTED else InviteStatus.DECLINED)
        val groups = if (accept) mutable.value.groups.map {
            if (it.id == invite.groupId) it.copy(memberIds = it.memberIds + actorId) else it
        } else mutable.value.groups
        mutable.value = mutable.value.copy(
            invitations = mutable.value.invitations.map { if (it.id == inviteId) updated else it },
            groups = groups
        )
        return updated
    }

    override suspend fun requestConnection(actorId: String, recipientId: String): Connection {
        requireUser(actorId)
        requireUser(recipientId)
        if (actorId == recipientId) throw ExpectedFailure("No puedes conectarte contigo mismo.")
        if (mutable.value.connections.any {
                setOf(it.requesterId, it.recipientId) == setOf(actorId, recipientId)
            }) throw ExpectedFailure("Ya existe una solicitud o conexión entre estos usuarios.")
        val connection = Connection(UUID.randomUUID().toString(), actorId, recipientId)
        mutable.value = mutable.value.copy(connections = mutable.value.connections + connection)
        return connection
    }

    override suspend fun acceptConnection(actorId: String, connectionId: String): Connection {
        val connection = findConnection(connectionId)
        if (connection.recipientId != actorId) throw ExpectedFailure("Solo el destinatario puede aceptar.")
        if (connection.status != ConnectionStatus.PENDING) throw ExpectedFailure("La conexión no está pendiente.")
        val accepted = connection.copy(status = ConnectionStatus.ACCEPTED)
        replaceConnection(accepted)
        return accepted
    }

    override suspend fun blockConnection(actorId: String, connectionId: String): Connection {
        val connection = findConnection(connectionId)
        if (actorId != connection.requesterId && actorId != connection.recipientId) {
            throw ExpectedFailure("No perteneces a esta conexión.")
        }
        if (connection.status == ConnectionStatus.BLOCKED) throw ExpectedFailure("La conexión ya está bloqueada.")
        val blocked = connection.copy(status = ConnectionStatus.BLOCKED)
        replaceConnection(blocked)
        return blocked
    }

    override suspend fun sendMessage(actorId: String, connectionId: String, text: String): ChatMessage {
        val connection = findConnection(connectionId)
        if (actorId != connection.requesterId && actorId != connection.recipientId) {
            throw ExpectedFailure("No perteneces a esta conexión.")
        }
        if (connection.status != ConnectionStatus.ACCEPTED) {
            throw ExpectedFailure("Solo puedes chatear con una conexión aceptada y no bloqueada.")
        }
        if (text.isBlank()) throw ExpectedFailure("Escribe un mensaje.")
        val message = ChatMessage(UUID.randomUUID().toString(), connectionId, actorId, text.trim(), now())
        mutable.value = mutable.value.copy(messages = mutable.value.messages + message)
        return message
    }

    override suspend fun postMoment(actorId: String, text: String): Moment {
        requireUser(actorId)
        if (text.isBlank()) throw ExpectedFailure("Escribe algo para publicar el momento.")
        val moment = Moment(UUID.randomUUID().toString(), actorId, text.trim(), now())
        mutable.value = mutable.value.copy(moments = mutable.value.moments + moment)
        return moment
    }

    override suspend fun comment(actorId: String, momentId: String, text: String): MomentComment {
        requireUser(actorId)
        if (mutable.value.moments.none { it.id == momentId }) throw ExpectedFailure("No se encontró el momento.")
        if (text.isBlank()) throw ExpectedFailure("Escribe un comentario.")
        val comment = MomentComment(UUID.randomUUID().toString(), momentId, actorId, text.trim(), now())
        mutable.value = mutable.value.copy(comments = mutable.value.comments + comment)
        return comment
    }

    override fun myGroups(userId: String) = mutable.value.groups.filter { userId in it.memberIds }
    override fun myInvitations(userId: String) = mutable.value.invitations.filter { it.recipientId == userId }
    override fun myConnections(userId: String) = mutable.value.connections.filter {
        userId == it.requesterId || userId == it.recipientId
    }
    override fun conversation(userId: String, connectionId: String): List<ChatMessage> {
        val connection = findConnection(connectionId)
        if (userId != connection.requesterId && userId != connection.recipientId) {
            throw ExpectedFailure("No perteneces a esta conversación.")
        }
        return mutable.value.messages.filter { it.connectionId == connectionId }
    }

    private fun findConnection(id: String) = mutable.value.connections.firstOrNull { it.id == id }
        ?: throw ExpectedFailure("No se encontró la conexión.")
    private fun replaceConnection(connection: Connection) {
        mutable.value = mutable.value.copy(connections = mutable.value.connections.map {
            if (it.id == connection.id) connection else it
        })
    }
}
