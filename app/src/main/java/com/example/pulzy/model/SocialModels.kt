package com.example.pulzy.model

import java.util.Date

data class SocialGroup(
    val id: String,
    val name: String,
    val creatorId: String,
    val memberIds: Set<String>
)
enum class InviteStatus { PENDING, ACCEPTED, DECLINED }
data class GroupInvite(
    val id: String,
    val groupId: String,
    val recipientId: String,
    val status: InviteStatus = InviteStatus.PENDING
)
enum class ConnectionStatus { PENDING, ACCEPTED, BLOCKED }
data class Connection(
    val id: String,
    val requesterId: String,
    val recipientId: String,
    val status: ConnectionStatus = ConnectionStatus.PENDING
)
data class ChatMessage(
    val id: String,
    val connectionId: String,
    val senderId: String,
    val text: String,
    val sentAt: Date
)
data class Moment(
    val id: String,
    val authorId: String,
    val text: String,
    val createdAt: Date
)
data class MomentComment(
    val id: String,
    val momentId: String,
    val authorId: String,
    val text: String,
    val createdAt: Date
)
