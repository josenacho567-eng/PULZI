package com.example.pulzy.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.pulzy.R
import com.example.pulzy.domain.model.DayForecast
import com.example.pulzy.domain.model.WeatherSnapshot
import com.example.pulzy.model.Event
import com.example.pulzy.ui.weather.WeatherPill
import kotlin.math.roundToInt
import com.example.pulzy.ui.evento.DetalleUbicacionEventoSection
import com.example.pulzy.ui.mapa.AndroidNavegadorMapa
import com.example.pulzy.ui.mapa.NavegadorMapa
import com.example.pulzy.ui.theme.*

enum class StatusTone {
    Yellow,
    Green,
    Red,
    Purple,
    Neutral
}

fun extractInitials(name: String): String {
    val tokens = name
        .replace('.', ' ')
        .replace('_', ' ')
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
    return when {
        tokens.isEmpty() -> "EP"
        tokens.size == 1 -> tokens[0].take(2).uppercase()
        else -> "${tokens.first().first()}${tokens.last().first()}".uppercase()
    }
}

fun firstDisplayName(name: String): String {
    val clean = name.replace('.', ' ').replace('_', ' ').trim()
    val first = clean.split(Regex("\\s+")).firstOrNull().orEmpty()
    return first.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        .ifBlank { "Estudiante" }
}

fun parseEventDateParts(date: String): Pair<String, String> {
    val dayMatch = Regex("\\b(\\d{1,2})\\b").find(date)
    val dayNumber = dayMatch?.value ?: "24"
    val firstWord = date.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
    val shortDay = when {
        firstWord.startsWith("Lun", ignoreCase = true) -> "LUN"
        firstWord.startsWith("Mar", ignoreCase = true) -> "MAR"
        firstWord.startsWith("Mi", ignoreCase = true) -> "MIÉ"
        firstWord.startsWith("Jue", ignoreCase = true) -> "JUE"
        firstWord.startsWith("Vie", ignoreCase = true) -> "VIE"
        firstWord.startsWith("S", ignoreCase = true) -> "SÁB"
        firstWord.startsWith("Dom", ignoreCase = true) -> "DOM"
        else -> firstWord.take(3).uppercase().ifBlank { "HOY" }
    }
    return shortDay to dayNumber
}

@Composable
fun PulziBrandMark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 24.sp
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = Violet)) {
                append("PULZI")
            }
            withStyle(SpanStyle(color = AccentDot)) {
                append(".")
            }
        },
        fontSize = fontSize,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-1.1).sp,
        modifier = modifier
    )
}

@Composable
fun PulziTopBar(
    modifier: Modifier = Modifier,
    title: String? = null,
    userInitials: String = "EP",
    onAvatarClick: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Paper)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            PulziBrandMark(
                fontSize = 23.sp,
                modifier = Modifier.align(Alignment.CenterStart)
            )

            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    letterSpacing = (-0.3).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                if (action != null) {
                    action()
                } else {
                    Surface(
                        color = Yellow,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .then(
                                if (onAvatarClick != null) Modifier.clickable { onAvatarClick() }
                                else Modifier
                            )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = userInitials,
                                color = Ink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = TopbarLine)
    }
}

@Composable
fun PulziStatusPill(
    text: String,
    tone: StatusTone = StatusTone.Neutral,
    leadingIcon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (tone) {
        StatusTone.Yellow -> YellowSoft to YellowInk
        StatusTone.Green -> GreenSoft to Green
        StatusTone.Red -> RedSoft to Red
        StatusTone.Purple -> VioletSoft to Violet
        StatusTone.Neutral -> Color(0xFFEEEAE4) to Color(0xFF6F6872)
    }

    Surface(
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PulziSectionTitle(
    title: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Ink,
            letterSpacing = (-0.3).sp
        )
        if (actionText != null) {
            if (onActionClick != null) {
                Text(
                    text = actionText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Violet,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onActionClick() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            } else {
                Text(
                    text = actionText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Muted
                )
            }
        }
    }
}

@Composable
fun PulziAvatar(
    initials: String,
    size: Dp = 32.dp,
    containerColor: Color = Violet,
    contentColor: Color = Color.White,
    borderColor: Color = Paper,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .border(2.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = contentColor,
            fontSize = (size.value * 0.32f).sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun PulziButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: PulziButtonVariant = PulziButtonVariant.Primary,
    enabled: Boolean = true
) {
    val (containerColor, contentColor) = when (variant) {
        PulziButtonVariant.Primary -> Violet to Color.White
        PulziButtonVariant.Secondary -> Yellow to Ink
        PulziButtonVariant.Outline -> Color.White to Ink
    }
    val border = if (variant == PulziButtonVariant.Outline) {
        BorderStroke(1.dp, Line)
    } else null

    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        enabled = enabled,
        shape = RoundedCornerShape(13.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.5f),
            disabledContentColor = contentColor.copy(alpha = 0.5f)
        ),
        border = border,
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 1.dp)
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = contentColor
        )
    }
}

@Composable
fun PulziField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isPassword: Boolean = false,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = singleLine,
            keyboardOptions = keyboardOptions,
            shape = RoundedCornerShape(12.dp),
            leadingIcon = leadingIcon,
            placeholder = placeholder?.let {
                { Text(it, color = Muted.copy(alpha = 0.75f), fontSize = 14.sp) }
            },
            visualTransformation = if (isPassword && !passwordVisible) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            trailingIcon = when {
                trailingIcon != null -> trailingIcon
                isPassword -> {
                    {
                        TextButton(
                            onClick = { passwordVisible = !passwordVisible },
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text(
                                text = if (passwordVisible) "Ocultar" else "Ver",
                                color = Violet,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                else -> null
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Ink,
                unfocusedTextColor = Ink,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                cursorColor = Violet,
                focusedBorderColor = Violet,
                unfocusedBorderColor = Line
            )
        )
    }
}

@Composable
fun Page(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxSize()
            .background(Paper)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = content
    )
}

@Composable
fun Heading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = title,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
            lineHeight = 33.sp,
            letterSpacing = (-0.8).sp
        )
        Text(
            text = subtitle,
            fontSize = 14.sp,
            color = Muted,
            lineHeight = 20.sp
        )
    }
}

@Composable
fun EventCard(
    event: Event,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onDetailClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    forecast: DayForecast? = null
) {
    val (shortDay, dayNum) = remember(event.date) { parseEventDateParts(event.date) }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(if (compact) 15.dp else 18.dp),
        border = BorderStroke(1.dp, Line),
        elevation = CardDefaults.cardElevation(defaultElevation = if (compact) 0.dp else 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onDetailClick() }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!compact) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.pulzi_event),
                        contentDescription = event.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent),
                                    endY = 180f
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PulziStatusPill(
                            text = event.topic,
                            tone = StatusTone.Purple
                        )
                        if (event.esAlAireLibre && forecast != null) {
                            WeatherPill(forecast = forecast)
                        }
                    }

                    Surface(
                        onClick = onToggleSave,
                        color = if (isSaved) Violet else Paper.copy(alpha = 0.94f),
                        contentColor = if (isSaved) Color.White else Ink,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSaved) PulziIcons.BookmarkFilled else PulziIcons.Bookmark,
                                contentDescription = if (isSaved) "Quitar de guardados" else "Guardar evento",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(13.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Date tile estilo Figma
                Column(
                    modifier = Modifier
                        .width(46.dp)
                        .height(52.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(VioletSoft),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = shortDay,
                        color = Violet,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp
                    )
                    Text(
                        text = dayNum,
                        color = Violet,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 20.sp
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = event.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        letterSpacing = (-0.2).sp
                    )
                    Text(
                        text = event.location,
                        fontSize = 12.sp,
                        color = Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (event.isFree) "Entrada libre" else "Con entrada",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (event.esAlAireLibre && forecast != null) {
                                WeatherPill(forecast = forecast)
                            }
                            Text(
                                text = event.topic,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Green
                            )
                        }
                    }
                }

                if (compact) {
                    Surface(
                        onClick = onToggleSave,
                        color = if (isSaved) VioletSoft else SurfaceSubtle,
                        contentColor = if (isSaved) Violet else Muted,
                        shape = CircleShape,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSaved) PulziIcons.BookmarkFilled else PulziIcons.Bookmark,
                                contentDescription = if (isSaved) "Quitar de guardados" else "Guardar evento",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EventDetailDialog(
    event: Event,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onDismiss: () -> Unit,
    navegadorMapa: NavegadorMapa? = null,
    weather: WeatherSnapshot? = null
) {
    val context = LocalContext.current
    val mapsNavigator = remember(context, navegadorMapa) {
        navegadorMapa ?: AndroidNavegadorMapa(context)
    }
    val orgInitials = remember(event.organizer) { extractInitials(event.organizer) }
    val hourForecast = remember(event, weather) {
        val fh = event.fechaHora
        if (fh != null && weather != null) {
            weather.hourForecastFor(fh)
        } else null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Paper,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 28.dp)
                .clip(RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Hero photo con botones flotantes (igual a EventDetailScreen en Figma)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.pulzi_event),
                            contentDescription = event.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Black.copy(alpha = 0.3f), Color.Transparent),
                                        endY = 210f
                                    )
                                )
                        )

                        Surface(
                            onClick = onDismiss,
                            color = Paper.copy(alpha = 0.94f),
                            contentColor = Ink,
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(14.dp)
                                .size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = PulziIcons.ChevronLeft,
                                    contentDescription = "Cerrar",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = onToggleSave,
                            color = if (isSaved) Violet else Paper.copy(alpha = 0.94f),
                            contentColor = if (isSaved) Color.White else Ink,
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(14.dp)
                                .size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isSaved) PulziIcons.BookmarkFilled else PulziIcons.Bookmark,
                                    contentDescription = if (isSaved) "Quitar de guardados" else "Guardar",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Cuerpo de detalle
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PulziStatusPill(text = event.topic, tone = StatusTone.Purple)
                            Text(
                                text = "Cupos disponibles",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Muted
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = event.title,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink,
                                lineHeight = 29.sp,
                                letterSpacing = (-0.6).sp
                            )
                            Text(
                                text = event.description,
                                fontSize = 14.sp,
                                color = Muted,
                                lineHeight = 21.sp
                            )
                        }

                        // Organizador (igual a .organizer en Figma)
                        Column {
                            HorizontalDivider(thickness = 1.dp, color = Line)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(Ink),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = orgInitials,
                                        color = Yellow,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Organiza",
                                        fontSize = 11.sp,
                                        color = Muted
                                    )
                                    Text(
                                        text = event.organizer,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                PulziStatusPill(text = "Verificado", tone = StatusTone.Green)
                            }
                            HorizontalDivider(thickness = 1.dp, color = Line)
                        }

                        // Lista de detalles con iconos en Violet
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            EventDetailInfoRow(
                                icon = PulziIcons.Calendar,
                                title = event.date,
                                subtitle = "Agenda universitaria PULZI"
                            )

                            if (hourForecast != null) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Line),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Clima durante el evento",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Ink
                                            )
                                            Text(
                                                text = "${hourForecast.condition.emoji} ${hourForecast.temperature.roundToInt()}°C",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Ink
                                            )
                                        }
                                        Text(
                                            text = "${hourForecast.condition.label}${hourForecast.rainProbability?.let { " · 🌧 $it% prob. lluvia" } ?: ""}",
                                            fontSize = 12.sp,
                                            color = Muted
                                        )
                                        if ((hourForecast.rainProbability ?: 0) >= 50) {
                                            Surface(
                                                color = RedSoft,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp)
                                            ) {
                                                Text(
                                                    text = "⚠️ Alta probabilidad de lluvia durante el evento. Te recomendamos llevar abrigo o paraguas.",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Red,
                                                    modifier = Modifier.padding(8.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            DetalleUbicacionEventoSection(
                                nombreLugar = event.location,
                                ubicacion = event.ubicacion,
                                onComoLlegarClick = { ubicacion ->
                                    mapsNavigator.abrirComoLlegar(ubicacion)
                                }
                            )
                            EventDetailInfoRow(
                                icon = PulziIcons.Ticket,
                                title = if (event.isFree) "Entrada libre para estudiantes" else "Entrada general",
                                subtitle = "Plan universitario verificado"
                            )
                        }
                    }
                }

                // Sticky action footer (igual a .sticky-action en Figma)
                HorizontalDivider(thickness = 1.dp, color = Line)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column {
                        Text(
                            text = "Acceso",
                            fontSize = 11.sp,
                            color = Muted
                        )
                        Text(
                            text = if (event.isFree) "Gratis" else "Bs 60",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
                    }

                    Button(
                        onClick = onToggleSave,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSaved) VioletSoft else Violet,
                            contentColor = if (isSaved) Violet else Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Icon(
                            imageVector = if (isSaved) PulziIcons.Check else PulziIcons.Bookmark,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isSaved) "Guardado" else "Guardar evento",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EventDetailInfoRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Violet,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(19.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Muted
            )
        }
    }
}
