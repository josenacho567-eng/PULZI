package com.example.pulzy.model

import androidx.compose.ui.graphics.Color
import java.time.LocalDateTime

data class Event(
    val id: String,
    val title: String,
    val topic: String,
    val date: String,
    val location: String,
    val description: String,
    val organizer: String,
    val isFree: Boolean = true,
    val cardBgColor: Color = Color.White,
    val ubicacion: UbicacionEvento? = null,
    val fechaHora: LocalDateTime? = null,
    val esAlAireLibre: Boolean = false,
    val venueId: String? = null,
    val creatorId: String = "",
    val capacity: Int = 100,
    val priceCents: Int = 0,
    val registrationClosed: Boolean = false
) {
    val startsAt get() = fechaHora?.atZone(java.time.ZoneId.systemDefault())?.toInstant()
}
