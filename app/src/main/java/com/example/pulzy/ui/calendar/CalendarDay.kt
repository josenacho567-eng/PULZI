package com.example.pulzy.ui.calendar

import java.time.LocalDate

/**
 * Modelo UI que representa una casilla de día en el calendario.
 */
data class CalendarDay(
    val date: LocalDate,
    val isCurrentMonth: Boolean,
    val type: DayType,
    val holidayName: String? = null,
    val isToday: Boolean = false,
    val isSelected: Boolean = false
)
