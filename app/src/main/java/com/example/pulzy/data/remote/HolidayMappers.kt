package com.example.pulzy.data.remote

import com.example.pulzy.domain.model.Holiday
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Funciones de mapeo DTO -> Modelo de dominio para feriados.
 */
fun HolidayDto.toDomain(): Holiday? {
    return try {
        val parsedDate = LocalDate.parse(this.date)
        Holiday(
            date = parsedDate,
            localName = this.localName ?: this.name,
            name = this.name
        )
    } catch (_: DateTimeParseException) {
        null
    }
}
