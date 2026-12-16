package com.example.pulzy.ui.social

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pulzy.data.ConnectionChatRepository
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.GroupRepository
import com.example.pulzy.data.MomentRepository
import com.example.pulzy.data.local.SessionDataStore
import com.example.pulzy.di.DatabaseContainer
import com.example.pulzy.model.ChatMessage
import com.example.pulzy.model.Connection
import com.example.pulzy.model.GroupInvite
import com.example.pulzy.model.Moment
import com.example.pulzy.model.MomentComment
import com.example.pulzy.model.SocialGroup
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SocialUiState(
    val grupos: List<SocialGroup> = emptyList(),
    val invitaciones: List<GroupInvite> = emptyList(),
    val conexiones: List<Connection> = emptyList(),
    val mensajesPorConexion: Map<String, List<ChatMessage>> = emptyMap(),
    val momentos: List<Moment> = emptyList(),
    val comentarios: List<MomentComment> = emptyList(),
    val error: String? = null
)

private data class DatosPrivadosSocial(
    val grupos: List<SocialGroup> = emptyList(),
    val invitaciones: List<GroupInvite> = emptyList(),
    val conexiones: List<Connection> = emptyList(),
    val mensajesPorConexion: Map<String, List<ChatMessage>> = emptyMap()
)

@OptIn(ExperimentalCoroutinesApi::class)
class SocialViewModel @JvmOverloads constructor(
    application: Application,
    private val groupRepository: GroupRepository = DatabaseContainer.socialRepository(application),
    private val connectionChatRepository: ConnectionChatRepository =
        DatabaseContainer.connectionChatRepository(),
    private val momentRepository: MomentRepository =
        (groupRepository as? MomentRepository) ?: DatabaseContainer.socialRepository(application),
    private val sessionDataStore: SessionDataStore = DatabaseContainer.sessionDataStore(application)
) : AndroidViewModel(application) {

    private val _error = MutableStateFlow<String?>(null)

    private val datosPrivados: Flow<DatosPrivadosSocial> =
        sessionDataStore.currentUserId.flatMapLatest { userId ->
            _error.value = null
            if (userId.isNullOrBlank()) {
                flowOf(DatosPrivadosSocial())
            } else {
                combine(
                    groupRepository.observarGruposDelUsuario(userId),
                    groupRepository.observarInvitacionesDelUsuario(userId),
                    connectionChatRepository.observarConexionesDelUsuario(userId),
                    connectionChatRepository.observarMensajesDelUsuario(userId)
                ) { grupos, invitaciones, conexiones, mensajes ->
                    DatosPrivadosSocial(
                        grupos = grupos,
                        invitaciones = invitaciones,
                        conexiones = conexiones,
                        mensajesPorConexion = mensajes
                    )
                }
            }
        }

    val uiState: StateFlow<SocialUiState> = combine(
        datosPrivados,
        momentRepository.observarMomentos(),
        momentRepository.observarComentarios(),
        _error
    ) { privados, momentos, comentarios, error ->
        SocialUiState(
            grupos = privados.grupos,
            invitaciones = privados.invitaciones,
            conexiones = privados.conexiones,
            mensajesPorConexion = privados.mensajesPorConexion,
            momentos = momentos,
            comentarios = comentarios,
            error = error
        )
    }.retryWhen { cause, _ ->
        if (cause is CancellationException) return@retryWhen false
        _error.value = "No se pudieron actualizar los datos. Reintentando…"
        delay(5_000)
        true
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SocialUiState()
    )

    fun crearGrupo(name: String) {
        ejecutar { userId ->
            groupRepository.createGroup(userId, name)
        }
    }

    fun invitarAGrupo(groupId: String, recipientId: String) {
        ejecutar { userId ->
            groupRepository.invite(userId, groupId, recipientId)
        }
    }

    fun responderInvitacion(inviteId: String, accept: Boolean) {
        ejecutar { userId ->
            groupRepository.respondInvite(userId, inviteId, accept)
        }
    }

    fun solicitarConexion(recipientId: String) {
        ejecutar { userId ->
            connectionChatRepository.requestConnection(userId, recipientId)
        }
    }

    fun aceptarConexion(connectionId: String) {
        ejecutar { userId ->
            connectionChatRepository.acceptConnection(userId, connectionId)
        }
    }

    fun bloquearConexion(connectionId: String) {
        ejecutar { userId ->
            connectionChatRepository.blockConnection(userId, connectionId)
        }
    }

    fun enviarMensaje(connectionId: String, text: String) {
        ejecutar { userId ->
            connectionChatRepository.sendMessage(userId, connectionId, text)
        }
    }

    fun publicarMomento(text: String) {
        ejecutar { userId ->
            momentRepository.postMoment(userId, text)
        }
    }

    fun comentarMomento(momentId: String, text: String) {
        ejecutar { userId ->
            momentRepository.comment(userId, momentId, text)
        }
    }

    fun limpiarError() {
        _error.value = null
    }

    private fun ejecutar(accion: suspend (userId: String) -> Unit) {
        viewModelScope.launch {
            val userId = sessionDataStore.currentUserId.first()
            if (userId.isNullOrBlank()) return@launch
            try {
                accion(userId)
                _error.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: ExpectedFailure) {
                _error.value = e.message
            } catch (_: Exception) {
                _error.value = "No se pudo completar la operación."
            }
        }
    }
}
