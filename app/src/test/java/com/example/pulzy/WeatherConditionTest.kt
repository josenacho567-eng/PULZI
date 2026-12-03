package com.example.pulzy

import com.example.pulzy.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherConditionTest {

    @Test
    fun testWmoCodeMapping() {
        assertEquals(WeatherCondition.CLEAR, WeatherCondition.fromWmo(0))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCondition.fromWmo(1))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCondition.fromWmo(2))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCondition.fromWmo(3))
        assertEquals(WeatherCondition.FOG, WeatherCondition.fromWmo(45))
        assertEquals(WeatherCondition.FOG, WeatherCondition.fromWmo(48))
        assertEquals(WeatherCondition.DRIZZLE, WeatherCondition.fromWmo(51))
        assertEquals(WeatherCondition.DRIZZLE, WeatherCondition.fromWmo(55))
        assertEquals(WeatherCondition.RAIN, WeatherCondition.fromWmo(61))
        assertEquals(WeatherCondition.RAIN, WeatherCondition.fromWmo(80))
        assertEquals(WeatherCondition.SNOW, WeatherCondition.fromWmo(71))
        assertEquals(WeatherCondition.SNOW, WeatherCondition.fromWmo(85))
        assertEquals(WeatherCondition.STORM, WeatherCondition.fromWmo(95))
        assertEquals(WeatherCondition.STORM, WeatherCondition.fromWmo(99))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCondition.fromWmo(null))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCondition.fromWmo(999))
    }
}
