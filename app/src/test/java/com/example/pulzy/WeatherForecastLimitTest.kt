package com.example.pulzy

import com.example.pulzy.domain.model.DayForecast
import com.example.pulzy.domain.model.WeatherCondition
import com.example.pulzy.domain.model.WeatherSnapshot
import java.time.LocalDate
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherForecastLimitTest {

    @Test
    fun testForecastForBoundaries() {
        val today = LocalDate.of(2025, 3, 28)
        val day0 = today
        val day1 = today.plusDays(1)
        val day2 = today.plusDays(2)
        val day3 = today.plusDays(3)
        val day4 = today.plusDays(4) // Límite de 5 días (hoy + 4)
        val day5 = today.plusDays(5) // Fuera de rango
        val yesterday = today.minusDays(1)
        val dayBeforeYesterday = today.minusDays(2)
        val threeDaysAgo = today.minusDays(3)

        val dummyForecast = DayForecast(
            maxTemperature = 18.0,
            minTemperature = 5.0,
            rainProbability = 10,
            condition = WeatherCondition.CLEAR
        )

        val dailyMap = mapOf(
            threeDaysAgo to dummyForecast,
            dayBeforeYesterday to dummyForecast,
            yesterday to dummyForecast,
            day0 to dummyForecast,
            day1 to dummyForecast,
            day2 to dummyForecast,
            day3 to dummyForecast,
            day4 to dummyForecast,
            day5 to dummyForecast
        )

        val snapshot = WeatherSnapshot(daily = dailyMap)

        // Verificaciones de bordes
        assertNotNull("Hoy debe retornar pronóstico", snapshot.forecastFor(day0, today = today))
        assertNotNull("Hoy + 1 debe retornar pronóstico", snapshot.forecastFor(day1, today = today))
        assertNotNull("Hoy + 4 debe retornar pronóstico", snapshot.forecastFor(day4, today = today))

        assertNotNull("Ayer debe retornar clima", snapshot.forecastFor(yesterday, today = today))
        assertNotNull("Anteayer debe retornar clima", snapshot.forecastFor(dayBeforeYesterday, today = today))
        assertNull("Hace 3 días debe retornar null", snapshot.forecastFor(threeDaysAgo, today = today))
        assertNull("Hoy + 5 (más lejano) debe retornar null", snapshot.forecastFor(day5, today = today))
    }
}
