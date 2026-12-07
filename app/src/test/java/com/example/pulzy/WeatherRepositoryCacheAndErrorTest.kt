package com.example.pulzy

import com.example.pulzy.data.remote.CurrentDto
import com.example.pulzy.data.remote.DailyDto
import com.example.pulzy.data.remote.WeatherApiService
import com.example.pulzy.data.remote.WeatherDto
import com.example.pulzy.data.remote.toDomain
import com.example.pulzy.data.repository.WeatherRepositoryImpl
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class WeatherRepositoryCacheAndErrorTest {

    private class FakeWeatherApiService(
        var responseDto: WeatherDto? = null,
        var exceptionToThrow: Exception? = null,
        var requestCount: Int = 0
    ) : WeatherApiService {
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
            requestCount++
            exceptionToThrow?.let { throw it }
            return responseDto ?: WeatherDto()
        }
    }

    @Test
    fun testGetWeatherSuccessAndCache() = runTest {
        val fakeDto = WeatherDto(
            current = CurrentDto(temperature2m = 15.0, weatherCode = 0),
            daily = DailyDto(
                time = listOf("2025-03-28"),
                temperature2mMax = listOf(18.0),
                temperature2mMin = listOf(5.0)
            )
        )
        val fakeApi = FakeWeatherApiService(responseDto = fakeDto)
        val repository = WeatherRepositoryImpl(fakeApi)

        val result1 = repository.getWeather()
        assertTrue(result1.isSuccess)
        assertEquals(15.0, result1.getOrNull()?.current?.temperature ?: 0.0, 0.001)
        assertEquals(1, fakeApi.requestCount)

        // La segunda llamada debe usar la caché en memoria y no realizar peticiones adicionales
        val result2 = repository.getWeather()
        assertTrue(result2.isSuccess)
        assertEquals(1, fakeApi.requestCount)
    }

    @Test
    fun cacheExpiresAtLaPazMidnight() {
        val repository = WeatherRepositoryImpl(FakeWeatherApiService())
        val zone = ZoneId.of("America/La_Paz")
        val yesterday = LocalDate.of(2026, 12, 6).atTime(23, 55).atZone(zone).toInstant().toEpochMilli()
        val today = LocalDate.of(2026, 12, 7).atTime(0, 5).atZone(zone).toInstant().toEpochMilli()
        repository.guardarClimaEnLocal(WeatherDto().toDomain(), yesterday)

        assertTrue(repository.obtenerClimaDeLocal(yesterday + 60_000) != null)
        assertTrue(repository.obtenerClimaDeLocal(today) == null)
    }

    @Test
    fun testGetWeatherHttpServerError() = runTest {
        val httpException = HttpException(
            Response.error<WeatherDto>(500, "Internal Error".toResponseBody(null))
        )
        val fakeApi = FakeWeatherApiService(exceptionToThrow = httpException)
        val repository = WeatherRepositoryImpl(fakeApi)

        val result = repository.getWeather()
        assertTrue(result.isFailure)
        val errorMessage = result.exceptionOrNull()?.message.orEmpty()
        assertTrue("El mensaje debe mencionar error de servidor o 500", errorMessage.contains("500") || errorMessage.contains("servidor"))
    }

    @Test
    fun testGetWeatherIOException() = runTest {
        val ioException = IOException("No internet connection")
        val fakeApi = FakeWeatherApiService(exceptionToThrow = ioException)
        val repository = WeatherRepositoryImpl(fakeApi)

        val result = repository.getWeather()
        assertTrue(result.isFailure)
        val errorMessage = result.exceptionOrNull()?.message.orEmpty()
        assertTrue("El mensaje debe indicar problemas de conexión", errorMessage.contains("conexión") || errorMessage.contains("internet"))
    }
}
