package com.example.pulzy.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pulzy.domain.model.DayForecast
import com.example.pulzy.domain.model.Holiday
import com.example.pulzy.domain.model.WeatherSnapshot
import com.example.pulzy.domain.model.WEATHER_ZONE
import com.example.pulzy.domain.model.WEATHER_PAST_DAYS_LIMIT
import com.example.pulzy.domain.model.WEATHER_FORECAST_DAYS_LIMIT
import kotlin.math.roundToInt
import com.example.pulzy.ui.PulziIcons
import com.example.pulzy.ui.theme.Ink
import com.example.pulzy.ui.theme.Line
import com.example.pulzy.ui.theme.Muted
import com.example.pulzy.ui.theme.Paper
import com.example.pulzy.ui.theme.PulzyTheme
import com.example.pulzy.ui.theme.Red
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.remember
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.pulzy.di.CalendarContainer
import com.example.pulzy.ui.theme.Violet
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Diálogo modal para abrir el Calendario Mensual de Feriados fuera de la pantalla de creación.
 */
@Composable
fun CalendarDialog(
    viewModel: CalendarViewModel = remember { CalendarViewModel(CalendarContainer.getHolidaysByYearUseCase) },
    weatherSnapshot: WeatherSnapshot? = null,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        onClick = onDismiss,
                        color = Color.White,
                        shape = CircleShape,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = PulziIcons.Close,
                                contentDescription = "Cerrar calendario",
                                tint = Ink,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                CalendarRoute(
                    viewModel = viewModel,
                    weatherSnapshot = weatherSnapshot
                )
            }
        }
    }
}

/**
 * Punto de entrada con estado del Calendario Mensual.
 */
@Composable
fun CalendarRoute(
    viewModel: CalendarViewModel,
    modifier: Modifier = Modifier,
    weatherSnapshot: WeatherSnapshot? = null,
    onDaySelected: ((LocalDate) -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsState()

    CalendarScreen(
        uiState = uiState,
        onPreviousMonth = viewModel::onPreviousMonth,
        onNextMonth = viewModel::onNextMonth,
        onDaySelected = { date ->
            viewModel.onDaySelected(date)
            onDaySelected?.invoke(date)
        },
        onRetry = viewModel::retry,
        modifier = modifier,
        weatherSnapshot = weatherSnapshot
    )
}

/**
 * Pantalla/Componente stateless de Calendario Mensual para PULZI.
 * Material 3, grilla de 7 columnas comenzando en lunes, accesibilidad sin depender solo de color,
 * priorización de feriados sobre fines de semana y visualización del feriado seleccionado.
 */
@Composable
fun CalendarScreen(
    uiState: CalendarUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDaySelected: (LocalDate) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    weatherSnapshot: WeatherSnapshot? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Paper,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, Line)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Encabezado con navegación de mes/año
            CalendarHeader(
                visibleMonth = uiState.visibleMonth,
                isLoading = uiState.isLoading,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth
            )

            // Banner de error con opción a reintentar (si falla la red)
            if (uiState.errorMessage != null) {
                BannerErrorCalendario(
                    mensaje = uiState.errorMessage,
                    onRetry = onRetry
                )
            }

            // Fila de encabezado de días de la semana (L M M J V S D)
            WeekDaysRow()

            // Grilla de 7 columnas con los días del mes
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                userScrollEnabled = false,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(uiState.days, key = { it.date.toString() }) { day ->
                    DayCell(
                        day = day,
                        onClick = { onDaySelected(day.date) }
                    )
                }
            }

            // Leyenda de colores e indicadores
            CalendarLegend()

            // Si hay un feriado seleccionado al tocar un día
            uiState.selectedHoliday?.let { holiday ->
                TarjeFeriadoSeleccionado(holiday = holiday)
            }

            // Clima reciente o pronóstico para el día seleccionado.
            uiState.selectedDay?.let { selectedDate ->
                val today = LocalDate.now(WEATHER_ZONE)
                val forecast = weatherSnapshot?.forecastFor(selectedDate, today)
                if (forecast != null) {
                    TarjetaClimaSeleccionado(forecast = forecast, isPast = selectedDate.isBefore(today))
                } else {
                    val inRange = !selectedDate.isBefore(today.minusDays(WEATHER_PAST_DAYS_LIMIT.toLong())) &&
                        !selectedDate.isAfter(today.plusDays((WEATHER_FORECAST_DAYS_LIMIT - 1).toLong()))
                    TarjetaClimaFueraDeRango(inRange = inRange)
                }
            }
        }
    }
}

@Composable
private fun CalendarHeader(
    visibleMonth: YearMonth,
    isLoading: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val monthName = visibleMonth.month.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es-BO"))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.forLanguageTag("es-BO")) else it.toString() }
    val yearText = visibleMonth.year.toString()

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$monthName $yearText",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            if (isLoading) {
                Spacer(Modifier.width(8.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = Violet
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onPreviousMonth,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = PulziIcons.ChevronLeft,
                    contentDescription = "Mes anterior",
                    tint = Ink,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onNextMonth,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = PulziIcons.ChevronRight,
                    contentDescription = "Mes siguiente",
                    tint = Ink,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun WeekDaysRow() {
    val weekDays = listOf("L", "M", "M", "J", "V", "S", "D")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        weekDays.forEachIndexed { index, day ->
            val isWeekendHeader = index >= 5
            Text(
                text = day,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isWeekendHeader) Violet else Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DayCell(
    day: CalendarDay,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Determinar fondos y colores según tipo de día y si pertenece al mes activo
    val backgroundColor = when {
        !day.isCurrentMonth -> Color.Transparent
        day.type == DayType.HOLIDAY -> PulziCalendarColors.holidayBackground
        day.type == DayType.WEEKEND -> PulziCalendarColors.weekendBackground
        else -> PulziCalendarColors.normalBackground
    }

    val contentColor = when {
        !day.isCurrentMonth -> PulziCalendarColors.outOfMonthContent
        day.type == DayType.HOLIDAY -> PulziCalendarColors.holidayContent
        day.type == DayType.WEEKEND -> PulziCalendarColors.weekendContent
        else -> PulziCalendarColors.normalContent
    }

    val borderModifier = if (day.isSelected) {
        Modifier.border(2.dp, PulziCalendarColors.selectedBorder, MaterialTheme.shapes.small)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.small)
            .background(backgroundColor)
            .then(borderModifier)
            .clickable(enabled = day.isCurrentMonth, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = day.date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (day.isToday || day.type == DayType.HOLIDAY) FontWeight.Bold else FontWeight.Normal,
                color = contentColor
            )

            // Accesibilidad: indicador visual explícito (punto rojo) para feriados
            if (day.isCurrentMonth && day.type == DayType.HOLIDAY) {
                Box(
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(Red)
                )
            } else if (day.isCurrentMonth && day.isToday) {
                // Indicador visual propio para el día actual (punto amarillo)
                Box(
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(PulziCalendarColors.todayIndicator)
                )
            }
        }
    }
}

@Composable
private fun CalendarLegend() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ElementoLeyenda(
            color = PulziCalendarColors.holidayBackground,
            bordeColor = Red,
            texto = "Feriado"
        )
        ElementoLeyenda(
            color = PulziCalendarColors.weekendBackground,
            bordeColor = Violet,
            texto = "Fin de semana"
        )
        ElementoLeyenda(
            color = PulziCalendarColors.todayIndicator,
            esCirculo = true,
            texto = "Hoy"
        )
    }
}

@Composable
private fun ElementoLeyenda(
    color: Color,
    texto: String,
    bordeColor: Color? = null,
    esCirculo: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val shape = if (esCirculo) CircleShape else MaterialTheme.shapes.extraSmall
        val border = bordeColor?.let { BorderStroke(1.dp, it) }
        Surface(
            modifier = Modifier.size(10.dp),
            shape = shape,
            color = color,
            border = border
        ) {}
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            color = Muted
        )
    }
}

@Composable
private fun BannerErrorCalendario(
    mensaje: String,
    onRetry: () -> Unit
) {
    Surface(
        color = PulziCalendarColors.holidayBackground,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, Red.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodySmall,
                color = Red,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onRetry,
                shape = MaterialTheme.shapes.extraSmall,
                border = BorderStroke(1.dp, Red)
            ) {
                Text(
                    text = "Reintentar",
                    style = MaterialTheme.typography.labelSmall,
                    color = Red
                )
            }
        }
    }
}

@Composable
private fun TarjeFeriadoSeleccionado(holiday: Holiday) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = PulziCalendarColors.holidayBackground
        ),
        border = BorderStroke(1.dp, Red.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Red)
            )
            Column {
                Text(
                    text = "Feriado: ${holiday.localName}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Red
                )
                if (holiday.name != holiday.localName) {
                    Text(
                        text = holiday.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = Red.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaClimaSeleccionado(forecast: DayForecast, isPast: Boolean) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        border = BorderStroke(1.dp, Line),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = forecast.condition.emoji,
                fontSize = 22.sp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${if (isPast) "Clima pasado (estimado)" else "Pronóstico clima"}: ${forecast.condition.label}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )
                Text(
                    text = "Máx ${forecast.maxTemperature.roundToInt()}° / Mín ${forecast.minTemperature.roundToInt()}°${if (isPast) forecast.precipitationSum?.let { " · 🌧 $it mm precipitación" } ?: "" else forecast.rainProbability?.let { " · 🌧 $it% prob. lluvia" } ?: ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
            }
        }
    }
}

@Composable
private fun TarjetaClimaFueraDeRango(inRange: Boolean) {
    Surface(
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = if (inRange) "Clima no disponible para este día" else "Clima disponible desde hace 2 días hasta los próximos 5 días",
            style = MaterialTheme.typography.bodySmall,
            color = Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
        )
    }
}

// =========================================================================
// PREVIEWS EN DISAÑO DE JETPACK COMPOSE
// =========================================================================

@Preview(name = "Calendario Estado Normal", showBackground = true)
@Composable
private fun CalendarScreenPreview() {
    val sampleDate = LocalDate.of(2026, 5, 1)
    val sampleHoliday = Holiday(sampleDate, "Día del Trabajo", "Labor Day")
    val days = List(42) { i ->
        val date = sampleDate.minusDays(4).plusDays(i.toLong())
        CalendarDay(
            date = date,
            isCurrentMonth = date.monthValue == 5,
            type = when {
                date == sampleDate -> DayType.HOLIDAY
                date.dayOfWeek.value >= 6 -> DayType.WEEKEND
                else -> DayType.NORMAL
            },
            holidayName = if (date == sampleDate) "Día del Trabajo" else null,
            isToday = date == LocalDate.now(),
            isSelected = date == sampleDate
        )
    }

    PulzyTheme {
        CalendarScreen(
            uiState = CalendarUiState(
                visibleMonth = YearMonth.of(2026, 5),
                days = days,
                selectedDay = sampleDate,
                selectedHoliday = sampleHoliday
            ),
            onPreviousMonth = {},
            onNextMonth = {},
            onDaySelected = {},
            onRetry = {}
        )
    }
}
