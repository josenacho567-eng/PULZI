package com.example.pulzy.data.repository

import com.example.pulzy.data.remote.WeatherApiService
import com.example.pulzy.data.remote.WeatherDto
import com.example.pulzy.domain.model.CurrentWeather
import com.example.pulzy.domain.model.DayForecast
import com.example.pulzy.domain.model.HourForecast
import com.example.pulzy.domain.model.WeatherCondition
import com.example.pulzy.domain.model.WeatherSnapshot
import com.example.pulzy.domain.repository.WeatherRepository
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeParseException
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException

/**
 * Implementación de [WeatherRepository] con caché en memoria (TTL 30 minutos) y ejecución en [Dispatchers.IO].
 */
class WeatherRepositoryImpl(
    private val api: WeatherApiService
) : WeatherRepository {

    private data class CacheEntry(
        val snapshot: WeatherSnapshot,
        val timestamp: Long
    )

    private val cache = AtomicReference<CacheEntry?>(null)

    companion object {
        const val TTL_MILLIS = 30 * 60 * 1000L // 30 minutos
    }

    override suspend fun getWeather(): Result<WeatherSnapshot> {
        val currentCache = cache.get()
        val now = System.currentTimeMillis()
        if (currentCache != null && (now - currentCache.timestamp) < TTL_MILLIS) {
            return Result.success(currentCache.snapshot)
        }

        return withContext(Dispatchers.IO) {
            try {
                val dto = api.getWeatherForecast()
                val snapshot = dto.toDomain()
                cache.set(CacheEntry(snapshot, System.currentTimeMillis()))
                Result.success(snapshot)
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                Result.failure(Exception("Error en el servidor de clima (${e.code()}). No se pudo obtener el pronóstico."))
            } catch (e: IOException) {
                Result.failure(Exception("Sin conexión a internet. No se pudo obtener el clima."))
            } catch (e: Exception) {
                Result.failure(Exception(e.message ?: "Error al cargar la información del clima."))
            }
        }
    }

    private fun WeatherDto.toDomain(): WeatherSnapshot {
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
                        condition = condition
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
}
