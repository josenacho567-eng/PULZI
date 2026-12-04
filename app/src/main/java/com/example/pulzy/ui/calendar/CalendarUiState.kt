package com.example.pulzy.ui.calendar

import com.example.pulzy.domain.model.Holiday
import java.time.LocalDate
import java.time.YearMonth

/**
 * Estado inmutable de la interfaz del Calendario Mensual.
 */
data class CalendarUiState(
    val visibleMonth: YearMonth = YearMonth.now(),
    val days: List<CalendarDay> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val selectedDay: LocalDate? = null,
    val selectedHoliday: Holiday? = null
)
