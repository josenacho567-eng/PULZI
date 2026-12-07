package com.example.pulzy.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Contrato Retrofit para consultar el pronóstico del clima de La Paz en Open-Meteo.
 * Reutiliza la única instancia de Retrofit de la aplicación mediante URL absoluta.
 */
interface WeatherApiService {

    /**
     * Obtiene el pronóstico meteorológico actual, diario y por horas para La Paz, Bolivia.
     * Endpoint: GET https://api.open-meteo.com/v1/forecast
     */
    @GET("https://api.open-meteo.com/v1/forecast")
    suspend fun getWeatherForecast(
        @Query("latitude") latitude: Double = LATITUDE,
        @Query("longitude") longitude: Double = LONGITUDE,
        @Query("timezone") timezone: String = TIMEZONE,
        @Query("current") current: String = CURRENT_PARAMS,
        @Query("daily") daily: String = DAILY_PARAMS,
        @Query("hourly") hourly: String = HOURLY_PARAMS,
        @Query("forecast_days") forecastDays: Int = FORECAST_DAYS,
        @Query("past_days") pastDays: Int = PAST_DAYS
    ): WeatherDto

    companion object {
        const val LATITUDE = -16.5
        const val LONGITUDE = -68.15
        const val TIMEZONE = "America/La_Paz"
        const val CURRENT_PARAMS = "temperature_2m,apparent_temperature,weather_code"
        const val DAILY_PARAMS = "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,precipitation_sum"
        const val HOURLY_PARAMS = "temperature_2m,precipitation_probability,weather_code"
        const val FORECAST_DAYS = 5
        const val PAST_DAYS = 2
    }
}
