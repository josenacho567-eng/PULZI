package com.example.pulzy.ui.weather

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.pulzy.domain.model.DayForecast
import com.example.pulzy.ui.PulziStatusPill
import com.example.pulzy.ui.StatusTone
import kotlin.math.roundToInt

/**
 * Pastilla de clima para eventos al aire libre ([EventCard]).
 * Muestra el clima (probabilidad de lluvia o temperatura/emoji) si existe pronóstico para ese día.
 */
@Composable
fun WeatherPill(
    forecast: DayForecast?,
    modifier: Modifier = Modifier
) {
    if (forecast == null) return

    val rainProb = forecast.rainProbability
    val tone = if (rainProb != null && rainProb >= 50) {
        StatusTone.Red
    } else {
        StatusTone.Neutral
    }

    val text = when {
        rainProb != null -> "${forecast.condition.emoji} $rainProb%"
        else -> "${forecast.condition.emoji} ${forecast.maxTemperature.roundToInt()}°"
    }

    PulziStatusPill(
        text = text,
        tone = tone,
        modifier = modifier
    )
}
