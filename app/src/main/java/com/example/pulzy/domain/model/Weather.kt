package com.example.pulzy.domain.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Límite estricto de días de pronóstico disponibles (hoy + 4 días siguientes = 5 días en total).
 */
const val WEATHER_FORECAST_DAYS_LIMIT = 5
const val WEATHER_PAST_DAYS_LIMIT = 2
val WEATHER_ZONE: ZoneId = ZoneId.of("America/La_Paz")

/**
 * Representación de los estados meteorológicos de WMO (World Meteorological Organization).
 */
enum class WeatherCondition(
    val emoji: String,
    val label: String
) {
    CLEAR("☀️", "Despejado"),
    PARTLY_CLOUDY("⛅", "Parcialmente nublado"),
    FOG("🌫️", "Niebla"),
    DRIZZLE("🌦️", "Llovizna"),
    RAIN("🌧️", "Lluvia"),
    SNOW("❄️", "Nieve"),
    STORM("⛈️", "Tormenta");

    companion object {
        /**
         * Mapea un código de la WMO al enum correspondiente.
         */
        fun fromWmo(code: Int?): WeatherCondition {
            return when (code) {
                0 -> CLEAR
                1, 2, 3 -> PARTLY_CLOUDY
                45, 48 -> FOG
                in 51..57 -> DRIZZLE
                in 61..67, in 80..82 -> RAIN
                in 71..77, 85, 86 -> SNOW
                in 95..99 -> STORM
                else -> PARTLY_CLOUDY
            }
        }
    }
}

/**
 * Clima actual en tiempo real.
 */
data class CurrentWeather(
    val temperature: Double,
    val apparentTemperature: Double,
    val condition: WeatherCondition
)

/**
 * Pronóstico diario para una fecha específica.
 */
data class DayForecast(
    val maxTemperature: Double,
    val minTemperature: Double,
    val rainProbability: Int?,
    val condition: WeatherCondition,
    val precipitationSum: Double? = null
)

/**
 * Pronóstico por hora para una hora específica.
 */
data class HourForecast(
    val temperature: Double,
    val rainProbability: Int?,
    val condition: WeatherCondition
)

/**
 * Snapshot inmutable del clima (actual, diario por fecha y por hora).
 */
data class WeatherSnapshot(
    val current: CurrentWeather? = null,
    val daily: Map<LocalDate, DayForecast> = emptyMap(),
    val hourly: Map<LocalDateTime, HourForecast> = emptyMap()
) {
    /**
     * Retorna el clima diario para [date] entre anteayer y hoy + 4 días.
     */
    fun forecastFor(date: LocalDate, today: LocalDate = LocalDate.now(WEATHER_ZONE)): DayForecast? {
        val minDate = today.minusDays(WEATHER_PAST_DAYS_LIMIT.toLong())
        val maxDate = today.plusDays((WEATHER_FORECAST_DAYS_LIMIT - 1).toLong())
        if (date.isBefore(minDate) || date.isAfter(maxDate)) {
            return null
        }
        return daily[date]
    }

    /**
     * Retorna el pronóstico por hora para [dateTime] ÚNICAMENTE si su fecha está dentro del rango permitido [hoy, hoy + 4 días].
     */
    fun hourForecastFor(dateTime: LocalDateTime, today: LocalDate = LocalDate.now()): HourForecast? {
        val date = dateTime.toLocalDate()
        val maxDate = today.plusDays((WEATHER_FORECAST_DAYS_LIMIT - 1).toLong())
        if (date.isBefore(today) || date.isAfter(maxDate)) {
            return null
        }
        val truncatedTime = dateTime.withMinute(0).withSecond(0).withNano(0)
        return hourly[truncatedTime] ?: hourly.entries.firstOrNull { (key, _) ->
            key.toLocalDate() == date && key.hour == dateTime.hour
        }?.value
    }
}
