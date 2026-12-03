package com.example.pulzy.domain.usecase

import com.example.pulzy.domain.model.Holiday
import com.example.pulzy.domain.repository.HolidayRepository

/**
 * Caso de uso para obtener los feriados por año.
 */
class GetHolidaysByYearUseCase(
    private val repository: HolidayRepository
) {
    suspend operator fun invoke(year: Int): Result<List<Holiday>> {
        return repository.getHolidaysByYear(year)
    }
}
