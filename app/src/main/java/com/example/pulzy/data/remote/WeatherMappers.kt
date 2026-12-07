package com.example.pulzy.data.remote

import com.example.pulzy.domain.model.CurrentWeather
import com.example.pulzy.domain.model.DayForecast
import com.example.pulzy.domain.model.HourForecast
import com.example.pulzy.domain.model.WeatherCondition
import com.example.pulzy.domain.model.WeatherSnapshot
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

/**
 * Funciones de mapeo DTO -> Modelo de dominio para pronóstico del clima.
 */
fun WeatherDto.toDomain(): WeatherSnapshot {
    val currentWeather = current?.let { curr ->
        val temp = curr.temperature2m ?: 0.0
        val appTemp = curr.apparentTemperature ?: temp
        val condition = WeatherCondition.fromWmo(curr.weatherCode)
        CurrentWeather(
            temperature = temp,
            apparentTemperature = appTemp,
            condition = condition
        )
    }

    val dailyMap = mutableMapOf<LocalDate, DayForecast>()
    daily?.let { d ->
        val count = d.time.size
        for (i in 0 until count) {
            try {
                val date = LocalDate.parse(d.time[i])
                val max = d.temperature2mMax.getOrNull(i) ?: 0.0
                val min = d.temperature2mMin.getOrNull(i) ?: 0.0
                val rainProb = d.precipitationProbabilityMax.getOrNull(i)
                val code = d.weatherCode.getOrNull(i)
                val condition = WeatherCondition.fromWmo(code)

                dailyMap[date] = DayForecast(
                    maxTemperature = max,
                    minTemperature = min,
                    rainProbability = rainProb,
                    condition = condition,
                    precipitationSum = d.precipitationSum.getOrNull(i)
                )
            } catch (_: DateTimeParseException) {
                // Descarta entradas con fechas no parseables
            }
        }
    }

    val hourlyMap = mutableMapOf<LocalDateTime, HourForecast>()
    hourly?.let { h ->
        val count = h.time.size
        for (i in 0 until count) {
            try {
                val dateTime = LocalDateTime.parse(h.time[i])
                val temp = h.temperature2m.getOrNull(i) ?: 0.0
                val rainProb = h.precipitationProbability.getOrNull(i)
                val code = h.weatherCode.getOrNull(i)
                val condition = WeatherCondition.fromWmo(code)

                hourlyMap[dateTime] = HourForecast(
                    temperature = temp,
                    rainProbability = rainProb,
                    condition = condition
                )
            } catch (_: DateTimeParseException) {
                // Descarta entradas no parseables
            }
        }
    }

    return WeatherSnapshot(
        current = currentWeather,
        daily = dailyMap,
        hourly = hourlyMap
    )
}
