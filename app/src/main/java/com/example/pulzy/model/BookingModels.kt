package com.example.pulzy.model

import java.util.Date

enum class Attendance { INVITED, CONFIRMED, DECLINED }
data class PlanSalida(
    val id: String,
    val creatorId: String,
    val eventId: String,
    val title: String,
    val participants: Map<String, Attendance>
)

enum class ReservationStatus { PENDING, CONFIRMED, CANCELED }
data class Reservation(
    val id: String,
    val planId: String,
    val eventId: String,
    val participantIds: Set<String>,
    val totalCents: Int,
    val paidCents: Int = 0,
    val expiresAt: Date,
    val status: ReservationStatus
)
