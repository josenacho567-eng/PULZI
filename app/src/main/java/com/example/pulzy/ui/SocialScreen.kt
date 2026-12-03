package com.example.pulzy.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pulzy.model.*
import com.example.pulzy.ui.theme.*

@Composable
fun SocialScreen(
    userId: String,
    groups: List<SocialGroup>,
    invitations: List<GroupInvite>,
    connections: List<Connection>,
    moments: List<Moment>,
    comments: List<MomentComment>,
    messagesFor: (String) -> List<ChatMessage>,
    onCreateGroup: (String) -> Unit,
    onInvite: (String, String) -> Unit,
    onRespondInvite: (String, Boolean) -> Unit,
    onRequestConnection: (String) -> Unit,
    onAcceptConnection: (String) -> Unit,
    onBlockConnection: (String) -> Unit,
    onSendMessage: (String, String) -> Unit,
    onPostMoment: (String) -> Unit,
    onComment: (String, String) -> Unit,
    error: String?,
    modifier: Modifier = Modifier
) {
    var groupName by remember { mutableStateOf("") }
    var inviteUserId by remember { mutableStateOf("") }
    var connectionUserId by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var momentText by remember { mutableStateOf("") }
    var commentText by remember { mutableStateOf("") }
    Page(modifier) {
        Heading("Tu comunidad", "Conecta con estudiantes, comparte momentos y conversa.")
        if (error != null) Text(error, color = MaterialTheme.colorScheme.error)

        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Grupos", fontWeight = FontWeight.Bold, color = Ink)
                PulziField(groupName, { groupName = it }, "Nombre del grupo")
                PulziButton("Crear grupo", { onCreateGroup(groupName) })
                groups.forEach { group ->
                    HorizontalDivider()
                    Text(group.name, fontWeight = FontWeight.Bold, color = Violet)
                    Text("${group.memberIds.size} miembro(s)", color = Ink)
                    if (group.creatorId == userId) {
                        PulziField(inviteUserId, { inviteUserId = it }, "ID del usuario a invitar")
                        TextButton(onClick = { onInvite(group.id, inviteUserId) }) { Text("Invitar") }
                    }
                }
                invitations.filter { it.status == InviteStatus.PENDING }.forEach { invitation ->
                    Text("Invitación al grupo ${invitation.groupId.take(8)}…", color = Ink)
                    Row {
                        TextButton(onClick = { onRespondInvite(invitation.id, true) }) { Text("Unirme") }
                        TextButton(onClick = { onRespondInvite(invitation.id, false) }) { Text("Rechazar") }
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Conexiones y chat", fontWeight = FontWeight.Bold, color = Ink)
                PulziField(connectionUserId, { connectionUserId = it }, "ID del usuario")
                PulziButton("Solicitar conexión", { onRequestConnection(connectionUserId) })
                connections.forEach { connection ->
                    HorizontalDivider()
                    val other = if (connection.requesterId == userId) connection.recipientId else connection.requesterId
                    Text("Con ${other.take(8)}… · ${when (connection.status) {
                        ConnectionStatus.PENDING -> "Pendiente"
                        ConnectionStatus.ACCEPTED -> "Aceptada"
                        ConnectionStatus.BLOCKED -> "Bloqueada"
                    }}", color = Ink)
                    if (connection.status == ConnectionStatus.PENDING && connection.recipientId == userId) {
                        TextButton(onClick = { onAcceptConnection(connection.id) }) { Text("Aceptar conexión") }
                    }
                    if (connection.status != ConnectionStatus.BLOCKED) {
                        TextButton(onClick = { onBlockConnection(connection.id) }) { Text("Bloquear") }
                    }
                    if (connection.status == ConnectionStatus.ACCEPTED) {
                        messagesFor(connection.id).forEach { chat ->
                            Text("${if (chat.senderId == userId) "Tú" else "Contacto"}: ${chat.text}", color = Ink)
                        }
                        PulziField(message, { message = it }, "Mensaje")
                        TextButton(onClick = { onSendMessage(connection.id, message) }) { Text("Enviar") }
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Momentos", fontWeight = FontWeight.Bold, color = Ink)
                PulziField(momentText, { momentText = it }, "¿Qué quieres compartir?", singleLine = false)
                PulziButton("Publicar momento", { onPostMoment(momentText) })
                moments.asReversed().forEach { moment ->
                    HorizontalDivider()
                    Text(moment.text, fontWeight = FontWeight.Medium, color = Ink)
                    Text("Por ${moment.authorId.take(8)}…", color = Violet)
                    comments.filter { it.momentId == moment.id }.forEach { comment ->
                        Text("↳ ${comment.text}", color = Ink)
                    }
                    PulziField(commentText, { commentText = it }, "Comentario")
                    TextButton(onClick = { onComment(moment.id, commentText) }) { Text("Comentar") }
                }
            }
        }
    }
}
