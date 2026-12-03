package com.example.pulzy.domain.repository

import com.example.pulzy.domain.model.Holiday

/**
 * Contrato del repositorio para consultar feriados por año.
 */
interface HolidayRepository {
    /**
     * Retorna la lista de feriados dentro de un [Result].
     */
    suspend fun getHolidaysByYear(year: Int): Result<List<Holiday>>
}
