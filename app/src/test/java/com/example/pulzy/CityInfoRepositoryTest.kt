package com.example.pulzy

import com.example.pulzy.data.remote.CurrentDto
import com.example.pulzy.data.remote.HolidayApiService
import com.example.pulzy.data.remote.HolidayDto
import com.example.pulzy.data.remote.WeatherApiService
import com.example.pulzy.data.remote.WeatherDto
import com.example.pulzy.data.repository.CityInfoRepositoryImpl
import com.example.pulzy.di.CalendarContainer
import com.example.pulzy.di.WeatherContainer
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class CityInfoRepositoryTest {
    private class WeatherApiFake : WeatherApiService {
        var calls = 0
        var failure: IOException? = null

        override suspend fun getWeatherForecast(
            latitude: Double,
            longitude: Double,
            timezone: String,
            current: String,
            daily: String,
            hourly: String,
            forecastDays: Int,
            pastDays: Int
        ): WeatherDto {
            calls++
            failure?.let { throw it }
            return WeatherDto(current = CurrentDto(temperature2m = 16.0, weatherCode = 0))
        }
    }

    private class HolidayApiFake : HolidayApiService {
        var calls = 0
        var failure: IOException? = null

        override suspend fun getHolidays(year: Int): List<HolidayDto> {
            calls++
            failure?.let { throw it }
            return listOf(HolidayDto(date = "$year-12-25", name = "Christmas Day", localName = "Navidad"))
        }
    }

    @Test fun oneRepositoryServesBothApisAndRetainsTheirCaches() = runTest {
        val weatherApi = WeatherApiFake()
        val holidayApi = HolidayApiFake()
        val repository = CityInfoRepositoryImpl(weatherApi, holidayApi)

        assertEquals(16.0, repository.getWeather().getOrThrow().current?.temperature ?: 0.0, 0.001)
        assertEquals("Navidad", repository.getHolidaysByYear(2026).getOrThrow().single().localName)
        repository.getWeather()
        repository.getHolidaysByYear(2026)

        assertEquals(1, weatherApi.calls)
        assertEquals(1, holidayApi.calls)
        repository.getHolidaysByYear(2027)
        assertEquals(2, holidayApi.calls)
    }

    @Test fun failureInOneApiDoesNotPreventTheOther() = runTest {
        val weatherApi = WeatherApiFake().apply { failure = IOException("sin red") }
        val holidayApi = HolidayApiFake()
        val repository = CityInfoRepositoryImpl(weatherApi, holidayApi)

        assertTrue(repository.getWeather().isFailure)
        assertTrue(repository.getHolidaysByYear(2026).isSuccess)
        assertEquals(1, holidayApi.calls)
    }

    @Test fun weatherAndCalendarUseTheSameRepositoryInstance() {
        assertSame(WeatherContainer.weatherRepository, CalendarContainer.holidayRepository)
    }
}
