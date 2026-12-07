package com.example.pulzy.ui.weather

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pulzy.domain.model.CurrentWeather
import com.example.pulzy.domain.model.DayForecast
import com.example.pulzy.domain.model.WeatherCondition
import com.example.pulzy.domain.model.WeatherSnapshot
import com.example.pulzy.domain.model.WEATHER_ZONE
import com.example.pulzy.ui.PulziIcons
import com.example.pulzy.ui.theme.Ink
import com.example.pulzy.ui.theme.Line
import com.example.pulzy.ui.theme.Muted
import com.example.pulzy.ui.theme.Paper
import com.example.pulzy.ui.theme.PulzyTheme
import com.example.pulzy.ui.theme.Violet
import com.example.pulzy.ui.theme.VioletSoft
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Tarjeta destacada del clima de La Paz para [HomeScreen].
 * Si [weather] es null (cargando, sin conexión o error), no renderiza nada.
 */
@Composable
fun WeatherChip(
    weather: WeatherSnapshot?,
    modifier: Modifier = Modifier
) {
    val current = weather?.current ?: return
    val todayForecast = remember(weather) { weather.forecastFor(LocalDate.now(WEATHER_ZONE)) }

    val rainProb = todayForecast?.rainProbability ?: 0
    val temp = current.temperature

    val phrase = remember(temp, rainProb) {
        when {
            rainProb >= 50 -> "Hoy llueve, mejor un plan bajo techo"
            temp < 12.0 || rainProb > 30 -> "Lleva abrigo"
            else -> "Buen día para un plan al aire libre"
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Line),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = current.condition.emoji,
                        fontSize = 28.sp
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${temp.roundToInt()}°C",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink
                            )
                            Text(
                                text = current.condition.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Muted
                            )
                        }
                        Text(
                            text = "La Paz · Hoy",
                            fontSize = 11.sp,
                            color = Muted
                        )
                    }
                }

                if (todayForecast != null) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${todayForecast.maxTemperature.roundToInt()}° / ${todayForecast.minTemperature.roundToInt()}°",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink
                        )
                        if (todayForecast.rainProbability != null) {
                            Text(
                                text = "🌧 ${todayForecast.rainProbability}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Violet
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(VioletSoft)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "💡 $phrase",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Violet
                )
            }
        }
    }
}

@Preview(name = "WeatherChip Preview", showBackground = true)
@Composable
private fun WeatherChipPreview() {
    val dummySnapshot = WeatherSnapshot(
        current = CurrentWeather(
            temperature = 14.5,
            apparentTemperature = 13.8,
            condition = WeatherCondition.PARTLY_CLOUDY
        ),
        daily = mapOf(
            LocalDate.now() to DayForecast(
                maxTemperature = 18.0,
                minTemperature = 6.0,
                rainProbability = 20,
                condition = WeatherCondition.PARTLY_CLOUDY
            )
        )
    )

    PulzyTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            WeatherChip(weather = dummySnapshot)
        }
    }
}
