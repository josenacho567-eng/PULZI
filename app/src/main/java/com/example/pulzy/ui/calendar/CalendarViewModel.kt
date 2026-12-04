package com.example.pulzy.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pulzy.domain.model.Holiday
import com.example.pulzy.domain.usecase.GetHolidaysByYearUseCase
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel que expone el estado inmutable del Calendario Mensual.
 * No contiene Context ni composables.
 */
class CalendarViewModel(
    private val getHolidaysByYearUseCase: GetHolidaysByYearUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private var holidaysCurrentYear: List<Holiday> = emptyList()
    private var loadedYear: Int? = null

    init {
        loadHolidaysForYear(_uiState.value.visibleMonth.year)
    }

    /**
     * Navega al mes anterior. Si cambia el año, vuelve a pedir los feriados.
     */
    fun onPreviousMonth() {
        val previousMonth = _uiState.value.visibleMonth.minusMonths(1)
        onMonthChanged(previousMonth)
    }

    /**
     * Navega al mes siguiente. Si cambia el año, vuelve a pedir los feriados.
     */
    fun onNextMonth() {
        val nextMonth = _uiState.value.visibleMonth.plusMonths(1)
        onMonthChanged(nextMonth)
    }

    /**
     * Selecciona un día en la grilla y verifica si es feriado para exponer su nombre.
     */
    fun onDaySelected(date: LocalDate) {
        val holiday = holidaysCurrentYear.firstOrNull { it.date == date }
        _uiState.update { state ->
            state.copy(
                selectedDay = date,
                selectedHoliday = holiday,
                days = state.days.map { day ->
                    day.copy(isSelected = day.date == date)
                }
            )
        }
    }

    /**
     * Reintenta la carga de feriados si ocurrió un error de red.
     */
    fun retry() {
        loadHolidaysForYear(_uiState.value.visibleMonth.year, force = true)
    }

    private fun onMonthChanged(newMonth: YearMonth) {
        val yearChanged = loadedYear != newMonth.year
        _uiState.update { it.copy(visibleMonth = newMonth) }

        if (yearChanged) {
            loadHolidaysForYear(newMonth.year)
        } else {
            recalculateDays(newMonth, holidaysCurrentYear)
        }
    }

    private fun loadHolidaysForYear(year: Int, force: Boolean = false) {
        if (!force && loadedYear == year && holidaysCurrentYear.isNotEmpty()) {
            recalculateDays(_uiState.value.visibleMonth, holidaysCurrentYear)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = getHolidaysByYearUseCase(year)

            result.onSuccess { holidays ->
                holidaysCurrentYear = holidays
                loadedYear = year
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        errorMessage = null
                    )
                }
                recalculateDays(_uiState.value.visibleMonth, holidays)
            }.onFailure { error ->
                // En caso de fallo de red, se mantiene la funcionalidad con los fines de semana
                loadedYear = year
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        errorMessage = error.message
                    )
                }
                recalculateDays(_uiState.value.visibleMonth, emptyList())
            }
        }
    }

    private fun recalculateDays(visibleMonth: YearMonth, holidays: List<Holiday>) {
        val today = LocalDate.now()
        val holidaysMap = holidays.associateBy { it.date }

        val firstOfMonth = visibleMonth.atDay(1)
        val dayOfWeekValue = firstOfMonth.dayOfWeek.value // 1 (Mon) a 7 (Sun)
        val offsetDays = (dayOfWeekValue - 1).toLong()

        val startDate = firstOfMonth.minusDays(offsetDays)
        val totalCells = 42

        val daysList = List(totalCells) { index ->
            val currentDate = startDate.plusDays(index.toLong())
            val isCurrentMonth = currentDate.month == visibleMonth.month && currentDate.year == visibleMonth.year

            val holiday = holidaysMap[currentDate]
            val isWeekend = currentDate.dayOfWeek == DayOfWeek.SATURDAY || currentDate.dayOfWeek == DayOfWeek.SUNDAY

            // Prioridad estricta: Feriado > Fin de semana > Normal
            val type = when {
                holiday != null -> DayType.HOLIDAY
                isWeekend -> DayType.WEEKEND
                else -> DayType.NORMAL
            }

            CalendarDay(
                date = currentDate,
                isCurrentMonth = isCurrentMonth,
                type = type,
                holidayName = holiday?.localName ?: holiday?.name,
                isToday = currentDate == today,
                isSelected = currentDate == _uiState.value.selectedDay
            )
        }

        val selectedHoliday = _uiState.value.selectedDay?.let { selected ->
            holidaysMap[selected]
        }

        _uiState.update { state ->
            state.copy(
                days = daysList,
                selectedHoliday = selectedHoliday
            )
        }
    }
}
