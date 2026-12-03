package com.example.pulzy.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pulzy.domain.model.WeatherSnapshot
import com.example.pulzy.model.DemoEvents
import com.example.pulzy.model.Event
import com.example.pulzy.ui.theme.*
import com.example.pulzy.ui.weather.WeatherChip

@Composable
fun HomeScreen(
    userLikedTopics: Set<String>,
    savedEventIds: Set<String>,
    onToggleSave: (String) -> Unit,
    onNavigateToEvents: (topicFilter: String?) -> Unit,
    modifier: Modifier = Modifier,
    events: List<Event> = DemoEvents.list,
    userName: String = "Estudiante PULZI",
    onNavigateToProfile: () -> Unit = {},
    weather: WeatherSnapshot? = null
) {
    var selectedEventId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedEventForDetail = remember(selectedEventId, events) {
        events.firstOrNull { it.id == selectedEventId }
    }

    // Filtrar estrictamente solo los eventos de los temas que le gustan al usuario
    val recommendedEvents = remember(userLikedTopics, events) {
        events.filter { event -> userLikedTopics.contains(event.topic) }
    }

    // Destacado principal (primer guardado o primer recomendado)
    val featuredEvent = remember(recommendedEvents, savedEventIds) {
        recommendedEvents.firstOrNull { savedEventIds.contains(it.id) }
            ?: recommendedEvents.firstOrNull()
    }

    val displayFirstName = remember(userName) { firstDisplayName(userName) }
    val userInitials = remember(userName) { extractInitials(userName) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Paper)
    ) {
        PulziTopBar(
            userInitials = userInitials,
            onAvatarClick = onNavigateToProfile
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Saludo estilo Figma (eyebrow + Hola, Nombre • + lead)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "LA PAZ, BOLIVIA · A TU RITMO",
                    color = Violet,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = buildAnnotatedString {
                        append("Hola, $displayFirstName ")
                        withStyle(SpanStyle(color = AccentDot)) { append("•") }
                    },
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    lineHeight = 33.sp,
                    letterSpacing = (-0.8).sp
                )
                Text(
                    text = "Tu semana universitaria se ve bien.",
                    fontSize = 14.sp,
                    color = Muted
                )
            }

            // Tarjeta de clima de La Paz
            WeatherChip(weather = weather)

            // Tarjeta morada destacada estilo Figma (.next-plan)
            Card(
                colors = CardDefaults.cardColors(containerColor = Violet),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (featuredEvent != null) {
                            selectedEventId = featuredEvent.id
                        } else {
                            onNavigateToEvents(null)
                        }
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PulziStatusPill(
                            text = if (featuredEvent != null && savedEventIds.contains(featuredEvent.id)) {
                                "Próximo plan"
                            } else {
                                "Destacado para ti"
                            },
                            tone = StatusTone.Yellow
                        )
                        Text(
                            text = featuredEvent?.topic ?: "La Paz",
                            color = VioletOnDarkMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = featuredEvent?.title ?: "Menos rutina.\nMás historias.",
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 26.sp,
                        letterSpacing = (-0.4).sp
                    )

                    if (featuredEvent != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = PulziIcons.Calendar,
                                    contentDescription = null,
                                    tint = VioletOnDarkMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = featuredEvent.date,
                                    color = VioletOnDarkMuted,
                                    fontSize = 13.sp
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = PulziIcons.MapPin,
                                    contentDescription = null,
                                    tint = VioletOnDarkMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = featuredEvent.location,
                                    color = VioletOnDarkMuted,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Encuentros, música y cultura pensados para tu vida universitaria en La Paz.",
                            color = VioletOnDarkMuted,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Avatares superpuestos estilo Figma (.people-row)
                        Box {
                            PulziAvatar(
                                initials = "AG",
                                size = 30.dp,
                                containerColor = VioletDark,
                                contentColor = Color.White,
                                borderColor = Violet
                            )
                            PulziAvatar(
                                initials = "LS",
                                size = 30.dp,
                                containerColor = GoldAvatar,
                                contentColor = Ink,
                                borderColor = Violet,
                                modifier = Modifier.padding(start = 22.dp)
                            )
                            PulziAvatar(
                                initials = "+2",
                                size = 30.dp,
                                containerColor = CreamAvatar,
                                contentColor = Ink,
                                borderColor = Violet,
                                modifier = Modifier.padding(start = 44.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (featuredEvent != null) "Ver plan" else "Explorar agenda",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = PulziIcons.ChevronRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Sección "Para ti" con eventos recomendados estilo Figma (.event-card.compact)
            PulziSectionTitle(
                title = "Para ti",
                actionText = "Ver todos",
                onActionClick = { onNavigateToEvents(null) }
            )

            if (recommendedEvents.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Line),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(SurfaceSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = PulziIcons.Calendar,
                                contentDescription = null,
                                tint = Violet,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "No hay eventos para tus temas seleccionados",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Ink,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Explora todos los eventos en La Paz o actualiza tus intereses en tu perfil.",
                            fontSize = 13.sp,
                            color = Muted,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        PulziButton(
                            text = "Explorar eventos",
                            onClick = { onNavigateToEvents(null) }
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    recommendedEvents.forEach { event ->
                        val isSaved = savedEventIds.contains(event.id)
                        val forecast = if (event.esAlAireLibre && event.fechaHora != null) {
                            weather?.forecastFor(event.fechaHora.toLocalDate())
                        } else null

                        EventCard(
                            event = event,
                            isSaved = isSaved,
                            onToggleSave = { onToggleSave(event.id) },
                            onDetailClick = { selectedEventId = event.id },
                            compact = true,
                            forecast = forecast
                        )
                    }
                }
            }

            // Sección de temas favoritos estilo Figma (.interest-list)
            if (userLikedTopics.isNotEmpty()) {
                PulziSectionTitle(
                    title = "Tus temas favoritos",
                    actionText = "Editar",
                    onActionClick = onNavigateToProfile
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    userLikedTopics.forEach { topic ->
                        Surface(
                            color = VioletSoft,
                            contentColor = Violet,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onNavigateToEvents(topic) }
                        ) {
                            Text(
                                text = topic,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Violet,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Franja inferior cálida estilo Figma (.crew-strip / footer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .clickable { onNavigateToEvents("★ Guardados") }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Violet),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "LP",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Hecho a 3.600 metros",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Text(
                        text = if (savedEventIds.isEmpty()) {
                            "Guarda tus eventos favoritos para verlos aquí"
                        } else {
                            "${savedEventIds.size} evento(s) guardado(s) en tu agenda"
                        },
                        fontSize = 12.sp,
                        color = Muted
                    )
                }
                Icon(
                    imageVector = PulziIcons.ChevronRight,
                    contentDescription = null,
                    tint = Muted,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(Modifier.height(4.dp))
        }
    }

    // Modal de detalle del evento estilo EventDetailScreen de Figma
    selectedEventForDetail?.let { event ->
        EventDetailDialog(
            event = event,
            isSaved = savedEventIds.contains(event.id),
            onToggleSave = { onToggleSave(event.id) },
            onDismiss = { selectedEventId = null },
            weather = weather
        )
    }
}

@Preview(name = "HomeScreen Preview", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HomeScreenPreview() {
    PulzyTheme {
        HomeScreen(
            userLikedTopics = setOf("Música", "Cultura", "Comunidad"),
            savedEventIds = setOf("evt_1"),
            onToggleSave = {},
            onNavigateToEvents = {},
            userName = "María Rivera"
        )
    }
}
