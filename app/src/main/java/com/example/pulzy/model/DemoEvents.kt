package com.example.pulzy.model

import androidx.compose.ui.graphics.Color
import java.util.Calendar
import java.util.Date
import java.util.UUID

data class Event(
    val id: String,
    val title: String,
    val topic: String,
    val date: Date,
    val location: String,
    val description: String,
    val organizer: String,
    val isFree: Boolean = true,
    val cardBgColor: Color = Color.White,
    val venueId: String? = null,
    val creatorId: String = "",
    val capacity: Int = 100,
    val priceCents: Int = 0,
    val registrationClosed: Boolean = false
)

typealias Evento = Event

enum class VenueRole { ADMIN, MANAGER }
data class VenueAccess(val userId: String, val role: VenueRole, val active: Boolean,
    val id: String = UUID.randomUUID().toString())
data class Establishment(
    val id: String,
    val name: String,
    val location: String,
    val creatorId: String,
    val access: List<VenueAccess> = emptyList()
)

object DemoEvents {
    val topics = listOf("Música", "Cultura", "Comunidad", "Deportes", "Tecnología", "Vida Nocturna")
    private fun future(days: Int): Date = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, days)
        set(Calendar.HOUR_OF_DAY, 18)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
    }.time

    val list: List<Event> = listOf(
        Event("evt_1", "Sesión Acústica Universitaria", "Música", future(14), "Plaza Abaroa, Sopocachi",
            "Artistas emergentes de distintas universidades de La Paz se reúnen para una tarde de música en vivo, indie y folklore acústico al aire libre.",
            "Colectivo Musical Universitario", cardBgColor = Color(0xFFE8DBFF)),
        Event("evt_2", "Ruta Nocturna de Museos y Galerías", "Cultura", future(21), "Calle Jaén y Centro Histórico",
            "Recorrido guiado nocturno con descuentos especiales para estudiantes. Arte colonial, exposiciones contemporáneas y mitos paceños.",
            "Cultura Paceña Estudiantil", cardBgColor = Color(0xFFFFF1C5)),
        Event("evt_3", "Torneo de Fútsal Interfacultades", "Deportes", future(28), "Cancha Zapata, Miraflores",
            "Ven a competir o alentar a las delegaciones universitarias. Habrá música en vivo, trofeos y feria gastronómica juvenil.",
            "Liga Deportiva Estudiantil", cardBgColor = Color(0xFFE1EED4)),
        Event("evt_4", "Hackathon Estudiantil La Paz Innova", "Tecnología", future(35), "Campus Cota Cota, La Paz",
            "24 horas intensivas para prototipar soluciones tecnológicas a problemas urbanos de La Paz. Mentores tech, pizza y premios.",
            "Rama Estudiantil IEEE", cardBgColor = Color(0xFFFFE3E3)),
        Event("evt_5", "Picnic y Trueque de Libros y Apuntes", "Comunidad", future(42), "Parque Urbano Central",
            "Intercambia libros de texto, guías de estudio y material académico con estudiantes de otras facultades mientras compartes en el parque.",
            "Red Universitaria La Paz", cardBgColor = Color(0xFFD0F4DE)),
        Event("evt_6", "Noche de Jam y Batalla de Bandas", "Vida Nocturna", future(49), "Pub Cultural, San Pedro",
            "Presentaciones de bandas locales emergentes. Entrada libre presentando carnet de estudiante universitario.",
            "Movimiento Universitario", cardBgColor = Color(0xFFE5D4FF))
    )
}
