package com.example.pulzy.data.remote

import retrofit2.http.GET
import retrofit2.http.Path

/**
 * Contrato Retrofit para consultar los feriados de Bolivia en Nager.Date.
 * Reutiliza la única instancia de Retrofit de la aplicación mediante URL absoluta.
 */
interface HolidayApiService {

    /**
     * Obtiene la lista de feriados oficial de Bolivia para un año determinado.
     * Endpoint: GET https://nagerholidays.com/api/v4/Holidays/BO/{year}
     */
    @GET("https://nagerholidays.com/api/v4/Holidays/BO/{year}")
    suspend fun getHolidays(
        @Path("year") year: Int
    ): List<HolidayDto>
}
