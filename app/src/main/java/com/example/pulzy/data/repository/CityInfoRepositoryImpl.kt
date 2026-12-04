package com.example.pulzy.data.repository

import com.example.pulzy.data.remote.HolidayApiService
import com.example.pulzy.data.remote.WeatherApiService
import com.example.pulzy.domain.model.Holiday
import com.example.pulzy.domain.model.WeatherSnapshot
import com.example.pulzy.domain.repository.CityInfoRepository

/**
 * Un repositorio de datos para Open-Meteo y Nager.Date.
 *
 * Reutiliza las implementaciones existentes para conservar el caché y
 * el tratamiento de errores de cada API.
 */
class CityInfoRepositoryImpl(
    weatherApi: WeatherApiService,
    holidayApi: HolidayApiService
) : CityInfoRepository {
    private val weather = WeatherRepositoryImpl(weatherApi)
    private val holidays = HolidayRepositoryImpl(holidayApi)

    override suspend fun getWeather(): Result<WeatherSnapshot> = weather.getWeather()

    override suspend fun getHolidaysByYear(year: Int): Result<List<Holiday>> =
        holidays.getHolidaysByYear(year)
}
