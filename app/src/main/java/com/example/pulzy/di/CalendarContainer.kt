package com.example.pulzy.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.pulzy.data.remote.RetrofitClient
import com.example.pulzy.data.repository.HolidayRepositoryImpl
import com.example.pulzy.domain.repository.HolidayRepository
import com.example.pulzy.domain.usecase.GetHolidaysByYearUseCase
import com.example.pulzy.ui.calendar.CalendarViewModel

/**
 * Contenedor de inyección manual (Composition Root) para el Calendario Mensual.
 * Sigue la convención del proyecto utilizada en [GeocodingContainer].
 */
object CalendarContainer {

    val holidayRepository: HolidayRepository by lazy {
        HolidayRepositoryImpl(api = RetrofitClient.holidayApiService)
    }

    val getHolidaysByYearUseCase: GetHolidaysByYearUseCase by lazy {
        GetHolidaysByYearUseCase(repository = holidayRepository)
    }

    fun calendarViewModelFactory(): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(CalendarViewModel::class.java)) {
                "ViewModel desconocido: ${modelClass.name}"
            }
            return CalendarViewModel(
                getHolidaysByYearUseCase = getHolidaysByYearUseCase
            ) as T
        }
    }
}
