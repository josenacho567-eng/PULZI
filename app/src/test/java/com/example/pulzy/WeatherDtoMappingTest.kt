package com.example.pulzy

import com.example.pulzy.data.remote.RetrofitClient
import com.example.pulzy.data.remote.WeatherDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherDtoMappingTest {

    @Test
    fun testWeatherDtoDeserializationWithNullFields() {
        val jsonString = """
            {
              "current": {
                "temperature_2m": 12.5,
                "apparent_temperature": 11.0,
                "weather_code": 0
              },
              "daily": {
                "time": ["2025-03-28"],
                "weather_code": [1],
                "temperature_2m_max": [18.0],
                "temperature_2m_min": [5.0],
                "precipitation_probability_max": [null]
              },
              "hourly": {
                "time": ["2025-03-28T12:00"],
                "temperature_2m": [14.0],
                "precipitation_probability": [null],
                "weather_code": [0]
              }
            }
        """.trimIndent()

        val dto = RetrofitClient.json.decodeFromString<WeatherDto>(jsonString)

        assertNotNull(dto.current)
        assertEquals(12.5, dto.current?.temperature2m ?: 0.0, 0.001)
        assertEquals(0, dto.current?.weatherCode)

        assertNotNull(dto.daily)
        assertEquals(1, dto.daily?.time?.size)
        assertNull(dto.daily?.precipitationProbabilityMax?.get(0))

        assertNotNull(dto.hourly)
        assertEquals(1, dto.hourly?.time?.size)
        assertNull(dto.hourly?.precipitationProbability?.get(0))
    }
}
