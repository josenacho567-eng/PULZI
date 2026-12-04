package com.example.pulzy.model

import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

object DemoEvents {
    val topics = listOf(
        "Música",
        "Cultura",
        "Comunidad",
        "Deportes",
        "Tecnología",
        "Vida Nocturna"
    )

    val catalogoTemas = topics.mapIndexed { index, nombre -> Tema(index + 1, nombre) }

    private val today: LocalDate get() = LocalDate.now()
    private val esLocale = Locale.forLanguageTag("es-BO")

    private fun formatDateText(date: LocalDate, timeStr: String): String {
        val dayName = date.dayOfWeek.getDisplayName(TextStyle.FULL, esLocale)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(esLocale) else it.toString() }
        val monthName = date.month.getDisplayName(TextStyle.SHORT, esLocale)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(esLocale) else it.toString() }
        return "$dayName ${date.dayOfMonth} de $monthName · $timeStr"
    }

    val list: List<Event> get() {
        val date1 = today
        val date2 = today.plusDays(1)
        val date3 = today.plusDays(2)
        val date4 = today.plusDays(3)
        val date5 = today.plusDays(4)
        val date6 = today.plusDays(7) // Fuera del rango de 5 días para pruebas

        return listOf(
            Event(
                id = "evt_1",
                title = "Sesión Acústica Universitaria",
                topic = "Música",
                date = formatDateText(date1, "18:00"),
                location = "Plaza Abaroa, Sopocachi",
                description = "Artistas emergentes de distintas universidades de La Paz se reúnen para una tarde de música en vivo, indie y folklore acústico al aire libre.",
                organizer = "Colectivo Musical Universitario",
                cardBgColor = Color(0xFFE8DBFF),
                ubicacion = UbicacionEvento(
                    latitud = -16.5105,
                    longitud = -68.1286,
                    direccionLegible = "Plaza Abaroa, Av. 20 de Octubre, Sopocachi, La Paz"
                ),
                fechaHora = LocalDateTime.of(date1, LocalTime.of(18, 0)),
                esAlAireLibre = true
            ),
            Event(
                id = "evt_2",
                title = "Ruta Nocturna de Museos y Galerías",
                topic = "Cultura",
                date = formatDateText(date2, "19:00"),
                location = "Calle Jaén y Centro Histórico",
                description = "Recorrido guiado nocturno con descuentos especiales para estudiantes. Arte colonial, exposiciones contemporáneas y mitos paceños.",
                organizer = "Cultura Paceña Estudiantil",
                cardBgColor = Color(0xFFFFF1C5),
                ubicacion = UbicacionEvento(
                    latitud = -16.4926,
                    longitud = -68.1355,
                    direccionLegible = "Calle Apolinar Jaén, Centro Histórico, La Paz"
                ),
                fechaHora = LocalDateTime.of(date2, LocalTime.of(19, 0)),
                esAlAireLibre = false
            ),
            Event(
                id = "evt_3",
                title = "Torneo de Fútsal Interfacultades",
                topic = "Deportes",
                date = formatDateText(date3, "10:00"),
                location = "Cancha Zapata, Miraflores",
                description = "Ven a competir o alentar a las delegaciones universitarias. Habrá música en vivo, trofeos y feria gastronómica juvenil.",
                organizer = "Liga Deportiva Estudiantil",
                cardBgColor = Color(0xFFE1EED4),
                ubicacion = UbicacionEvento(
                    latitud = -16.5037,
                    longitud = -68.1261,
                    direccionLegible = "Cancha Zapata, Zona Miraflores, La Paz"
                ),
                fechaHora = LocalDateTime.of(date3, LocalTime.of(10, 0)),
                esAlAireLibre = true
            ),
            Event(
                id = "evt_4",
                title = "Hackathon Estudiantil La Paz Innova",
                topic = "Tecnología",
                date = formatDateText(date4, "09:00"),
                location = "Campus Cota Cota, La Paz",
                description = "24 horas intensivas para prototipar soluciones tecnológicas a problemas urbanos de La Paz. Mentores tech, pizza y premios.",
                organizer = "Rama Estudiantil IEEE",
                cardBgColor = Color(0xFFFFE3E3),
                ubicacion = UbicacionEvento(
                    latitud = -16.5390,
                    longitud = -68.0672,
                    direccionLegible = "Campus Universitario Cota Cota, Calle 27, La Paz"
                ),
                fechaHora = LocalDateTime.of(date4, LocalTime.of(9, 0)),
                esAlAireLibre = false
            ),
            Event(
                id = "evt_5",
                title = "Picnic & Trueque de Libros y Apuntes",
                topic = "Comunidad",
                date = formatDateText(date5, "14:00"),
                location = "Parque Urbano Central",
                description = "Intercambia libros de texto, guías de estudio y material académico con estudiantes de otras facultades mientras compartes en el parque.",
                organizer = "Red Universitaria La Paz",
                cardBgColor = Color(0xFFD0F4DE),
                ubicacion = UbicacionEvento(
                    latitud = -16.5042,
                    longitud = -68.1282,
                    direccionLegible = "Parque Urbano Central, Av. del Ejército, La Paz"
                ),
                fechaHora = LocalDateTime.of(date5, LocalTime.of(14, 0)),
                esAlAireLibre = true
            ),
            Event(
                id = "evt_6",
                title = "Noche de Jam & Batalla de Bandas",
                topic = "Vida Nocturna",
                date = formatDateText(date6, "21:00"),
                location = "Pub Cultural, San Pedro",
                description = "Presentaciones de bandas locales emergentes. Entrada libre presentando carnet de estudiante universitario.",
                organizer = "Movimiento Universitario",
                cardBgColor = Color(0xFFE5D4FF),
                ubicacion = UbicacionEvento(
                    latitud = -16.5023,
                    longitud = -68.1356,
                    direccionLegible = "Plaza Sucre, Zona San Pedro, La Paz"
                ),
                fechaHora = LocalDateTime.of(date6, LocalTime.of(21, 0)),
                esAlAireLibre = true
            )
        )
    }

    val eventos: Map<String, Evento> get() = list.associate { ficha ->
        val id = ficha.id.removePrefix("evt_").toInt()
        val local = Establecimiento(
            id = id,
            nombre = ficha.organizer,
            direccion = ficha.location,
            cuentaDeCobro = "",
            responsable = AccesoLocal(id, Usuario(id = -id, nombre = ficha.organizer), RolLocal.ADMINISTRADOR),
            ubicacion = ficha.ubicacion
        )
        val evento = Evento(id, ficha.title, java.util.GregorianCalendar(2025, if (id <= 3) 2 else 3,
            listOf(28, 29, 30, 5, 6, 6)[id - 1], listOf(18, 19, 10, 9, 14, 21)[id - 1], 0).time, 100, java.math.BigDecimal.ZERO,
            catalogoTemas.first { it.nombre == ficha.topic }, local)
        local.crearEvento(evento)
        ficha.id to evento
    }
}
