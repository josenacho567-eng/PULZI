package com.example.pulzy.data.remote

import com.example.pulzy.model.ChatMessage
import com.example.pulzy.model.Connection
import com.example.pulzy.model.ConnectionStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.Date

@Serializable
internal data class ConexionChatDto(
    val id: String,
    @SerialName("solicitante_id") val solicitanteId: String,
    @SerialName("destinatario_id") val destinatarioId: String,
    val estado: ConnectionStatus
) {
    fun toDomain() = Connection(id, solicitanteId, destinatarioId, estado)
}

@Serializable
internal data class MensajeChatDto(
    val id: String,
    @SerialName("conexion_id") val conexionId: String,
    @SerialName("emisor_id") val emisorId: String,
    val texto: String,
    @SerialName("enviado_en_millis") val enviadoEnMillis: Long
) {
    fun toDomain() = ChatMessage(id, conexionId, emisorId, texto, Date(enviadoEnMillis))
}
