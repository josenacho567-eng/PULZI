package com.example.pulzy.data.repository

import com.example.pulzy.data.ConnectionChatRepository
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.remote.SqliteCloudDataSource
import com.example.pulzy.model.ChatMessage
import com.example.pulzy.model.Connection
import com.example.pulzy.model.ConnectionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import retrofit2.HttpException
import java.io.IOException
import java.util.UUID

/** Conexiones y mensajes remotos. Las consultas y escrituras usan endpoints separados. */
@OptIn(ExperimentalCoroutinesApi::class)
class RemoteConnectionChatRepository(
    private val cloud: SqliteCloudDataSource,
    private val pollIntervalMillis: Long = 5_000
) : ConnectionChatRepository {
    private val refresh = MutableStateFlow(0L)

    private fun invalidate() {
        refresh.update { it + 1 }
    }

    private fun <T> observar(initial: T, load: suspend () -> T): Flow<T> =
        refresh.flatMapLatest {
            flow {
                while (true) {
                    try {
                        emit(load())
                    } catch (_: IOException) {
                        // Conservar la última instantánea y reintentar la lectura.
                    } catch (e: HttpException) {
                        if (e.code() !in listOf(408, 429) && e.code() < 500) throw e
                    }
                    delay(pollIntervalMillis)
                }
            }
        }.onStart { emit(initial) }.flowOn(Dispatchers.IO)

    override fun observarConexionesDelUsuario(userId: String): Flow<List<Connection>> =
        if (userId.isBlank()) flowOf(emptyList())
        else observar(emptyList()) {
            cloud.listarConexiones(userId).filter { it.belongsTo(userId) }
        }

    override fun observarMensajesDelUsuario(userId: String): Flow<Map<String, List<ChatMessage>>> =
        if (userId.isBlank()) flowOf(emptyMap())
        else observar(emptyMap()) {
            cloud.listarMensajesUsuario(userId)
                .sortedWith(compareBy<ChatMessage> { it.sentAt }.thenBy { it.id })
                .groupBy { it.connectionId }
        }

    override fun observarConversacion(userId: String, connectionId: String): Flow<List<ChatMessage>> =
        if (userId.isBlank() || connectionId.isBlank()) flowOf(emptyList())
        else observar(emptyList()) {
            connection(userId, connectionId)
            cloud.listarMensajesConexion(userId, connectionId)
                .filter { it.connectionId == connectionId }
                .sortedWith(compareBy<ChatMessage> { it.sentAt }.thenBy { it.id })
        }

    override suspend fun requestConnection(actorId: String, recipientId: String): Connection {
        val recipient = recipientId.trim()
        if (actorId.isBlank() || recipient.isBlank()) throw ExpectedFailure("Introduce el ID del usuario.")
        if (actorId == recipient) throw ExpectedFailure("No puedes conectarte contigo mismo.")
        if (cloud.listarConexiones(actorId).any {
                (it.requesterId == actorId && it.recipientId == recipient) ||
                    (it.requesterId == recipient && it.recipientId == actorId)
            }) throw ExpectedFailure("Ya existe una solicitud o conexión entre estos usuarios.")
        val id = UUID.randomUUID().toString()
        cloud.solicitarConexion(id, actorId, recipient)
        invalidate()
        return connection(actorId, id)
    }

    override suspend fun acceptConnection(actorId: String, connectionId: String): Connection {
        val current = connection(actorId, connectionId)
        if (current.recipientId != actorId) throw ExpectedFailure("Solo el destinatario puede aceptar.")
        if (current.status != ConnectionStatus.PENDING) throw ExpectedFailure("La conexión no está pendiente.")
        cloud.aceptarConexion(actorId, connectionId)
        invalidate()
        return connection(actorId, connectionId).also {
            if (it.status != ConnectionStatus.ACCEPTED) throw ExpectedFailure("No se pudo aceptar la conexión.")
        }
    }

    override suspend fun blockConnection(actorId: String, connectionId: String): Connection {
        val current = connection(actorId, connectionId)
        if (current.status == ConnectionStatus.BLOCKED) throw ExpectedFailure("La conexión ya está bloqueada.")
        cloud.bloquearConexion(actorId, connectionId)
        invalidate()
        return connection(actorId, connectionId).also {
            if (it.status != ConnectionStatus.BLOCKED) throw ExpectedFailure("No se pudo bloquear la conexión.")
        }
    }

    override suspend fun sendMessage(actorId: String, connectionId: String, text: String): ChatMessage {
        val cleanText = text.trim()
        if (cleanText.isBlank()) throw ExpectedFailure("Escribe un mensaje.")
        val current = connection(actorId, connectionId)
        if (current.status != ConnectionStatus.ACCEPTED) {
            throw ExpectedFailure("Solo puedes chatear con una conexión aceptada y no bloqueada.")
        }
        val id = UUID.randomUUID().toString()
        cloud.enviarMensaje(id, actorId, connectionId, cleanText)
        invalidate()
        // La escritura no devuelve filas: consultar aparte la fecha asignada por el servidor.
        return cloud.listarMensajesConexion(actorId, connectionId).firstOrNull {
            it.id == id && it.connectionId == connectionId && it.senderId == actorId
        } ?: throw ExpectedFailure("No se pudo confirmar el mensaje. Revisa el historial antes de reenviarlo.")
    }

    private suspend fun connection(userId: String, id: String): Connection {
        if (userId.isBlank() || id.isBlank()) throw ExpectedFailure("No se encontró la conexión.")
        val result = cloud.obtenerConexion(userId, id)
            ?: throw ExpectedFailure("No se encontró la conexión.")
        if (result.id != id || !result.belongsTo(userId)) throw ExpectedFailure("No perteneces a esta conexión.")
        return result
    }

    private fun Connection.belongsTo(userId: String) =
        requesterId == userId || recipientId == userId
}
