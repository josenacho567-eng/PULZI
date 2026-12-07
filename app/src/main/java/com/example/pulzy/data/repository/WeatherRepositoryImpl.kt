package com.example.pulzy.data.repository

import com.example.pulzy.data.remote.WeatherApiService
import com.example.pulzy.data.remote.toDomain
import com.example.pulzy.domain.model.WeatherSnapshot
import com.example.pulzy.domain.model.WEATHER_ZONE
import com.example.pulzy.domain.repository.WeatherRepository
import java.io.IOException
import java.time.Instant
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException

/**
 * Implementación de [WeatherRepository] con las funciones de API y almacenamiento local
 * separadas para poder acoplarlas o desacoplarlas con facilidad.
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
        val now = System.currentTimeMillis()
        obtenerClimaDeLocal(now)?.let { cached ->
            return Result.success(cached)
        }

        return withContext(Dispatchers.IO) {
            try {
                val snapshot = obtenerClimaDeApi()
                guardarClimaEnLocal(snapshot, System.currentTimeMillis())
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

    // --- Funciones de API ---

    suspend fun obtenerClimaDeApi(): WeatherSnapshot {
        return api.getWeatherForecast().toDomain()
    }

    // --- Funciones de almacenamiento local ---

    fun obtenerClimaDeLocal(ahoraMillis: Long = System.currentTimeMillis()): WeatherSnapshot? {
        val currentCache = cache.get() ?: return null
        val cacheDate = Instant.ofEpochMilli(currentCache.timestamp).atZone(WEATHER_ZONE).toLocalDate()
        val currentDate = Instant.ofEpochMilli(ahoraMillis).atZone(WEATHER_ZONE).toLocalDate()
        return if (ahoraMillis >= currentCache.timestamp &&
            ahoraMillis - currentCache.timestamp < TTL_MILLIS && cacheDate == currentDate
        ) {
            currentCache.snapshot
        } else {
            null
        }
    }

    fun guardarClimaEnLocal(snapshot: WeatherSnapshot, ahoraMillis: Long = System.currentTimeMillis()) {
        cache.set(CacheEntry(snapshot, ahoraMillis))
    }
}
