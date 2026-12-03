package com.example.pulzy.ui.evento

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pulzy.model.SugerenciaDireccion
import com.example.pulzy.model.UbicacionEvento
import com.example.pulzy.ui.PulziIcons
import com.example.pulzy.ui.PulziStatusPill
import com.example.pulzy.ui.StatusTone
import com.example.pulzy.ui.theme.Green
import com.example.pulzy.ui.theme.GreenSoft
import com.example.pulzy.ui.theme.Ink
import com.example.pulzy.ui.theme.Line
import com.example.pulzy.ui.theme.Muted
import com.example.pulzy.ui.theme.Red
import com.example.pulzy.ui.theme.RedSoft
import com.example.pulzy.ui.theme.SurfaceWarm
import com.example.pulzy.ui.theme.Violet
import com.example.pulzy.ui.theme.VioletSoft
import com.example.pulzy.ui.theme.YellowInk
import com.example.pulzy.ui.theme.YellowSoft
import com.example.pulzy.ui.ubicacion.EstadoUbicacion
import com.example.pulzy.ui.ubicacion.UbicacionEventoUiState
import java.util.Locale

/**
 * Sección completa de ubicación del evento (stateless / state hoisting).
 * Muestra la dirección heredada del establecimiento por defecto y despliega el buscador
 * cuando el organizador activa "¿El evento es en otra ubicación?".
 */
@Composable
fun SeccionUbicacionEvento(
    uiState: UbicacionEventoUiState,
    onUsarUbicacionDistintaCambiado: (Boolean) -> Unit,
    onTextoBusquedaCambiado: (String) -> Unit,
    onSugerenciaElegida: (SugerenciaDireccion) -> Unit,
    onGeocodificarDireccionEscrita: () -> Unit,
    onConfirmarUbicacion: () -> Unit,
    onCancelar: () -> Unit,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Ubicación del evento",
            style = MaterialTheme.typography.labelLarge,
            color = Ink
        )

        // Dirección heredada por defecto (visible cuando NO se usa otra ubicación)
        if (!uiState.usarUbicacionDistinta) {
            TarjetaUbicacionConfirmada(
                ubicacion = uiState.ubicacionConfirmada ?: uiState.ubicacionEstablecimiento,
                etiqueta = "Heredada del establecimiento",
                tonalidad = StatusTone.Green
            )
        }

        // Toggle "¿El evento es en otra ubicación?"
        Surface(
            color = Color.White,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, if (uiState.usarUbicacionDistinta) Ink else Line),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onUsarUbicacionDistintaCambiado(!uiState.usarUbicacionDistinta) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "¿El evento es en otra ubicación?",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Text(
                        text = if (uiState.usarUbicacionDistinta) {
                            "Busca y confirma la dirección donde se realizará"
                        } else {
                            "Actívalo si no será en la dirección del establecimiento"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 11.sp,
                        color = Muted
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = uiState.usarUbicacionDistinta,
                    onCheckedChange = onUsarUbicacionDistintaCambiado,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Ink,
                        uncheckedThumbColor = Muted,
                        uncheckedTrackColor = SurfaceWarm,
                        uncheckedBorderColor = Line
                    )
                )
            }
        }

        // Sección expandible de búsqueda de direcciones
        AnimatedVisibility(visible = uiState.usarUbicacionDistinta) {
            BuscadorUbicacionExpandible(
                uiState = uiState,
                onTextoBusquedaCambiado = onTextoBusquedaCambiado,
                onSugerenciaElegida = onSugerenciaElegida,
                onGeocodificarDireccionEscrita = onGeocodificarDireccionEscrita,
                onConfirmarUbicacion = onConfirmarUbicacion,
                onCancelar = onCancelar,
                onReintentar = onReintentar
            )
        }
    }
}

@Composable
private fun BuscadorUbicacionExpandible(
    uiState: UbicacionEventoUiState,
    onTextoBusquedaCambiado: (String) -> Unit,
    onSugerenciaElegida: (SugerenciaDireccion) -> Unit,
    onGeocodificarDireccionEscrita: () -> Unit,
    onConfirmarUbicacion: () -> Unit,
    onCancelar: () -> Unit,
    onReintentar: () -> Unit
) {
    Surface(
        color = SurfaceWarm,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, Line),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = uiState.textoBusqueda,
                onValueChange = onTextoBusquedaCambiado,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                leadingIcon = {
                    Icon(
                        imageVector = PulziIcons.Search,
                        contentDescription = null,
                        tint = Muted,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = if (uiState.textoBusqueda.isNotEmpty()) {
                    {
                        IconButton(onClick = { onTextoBusquedaCambiado("") }) {
                            Icon(
                                imageVector = PulziIcons.Close,
                                contentDescription = "Limpiar dirección",
                                tint = Muted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else null,
                placeholder = {
                    Text(
                        text = "Ej. Av. 20 de Octubre, Sopocachi",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted.copy(alpha = 0.8f)
                    )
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

            when (val estado = uiState.estado) {
                is EstadoUbicacion.Inactivo -> {
                    Text(
                        text = "Escribe al menos 2 caracteres para ver sugerencias en Bolivia.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.sp,
                        color = Muted
                    )
                }

                is EstadoUbicacion.Cargando -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Violet
                        )
                        Text(
                            text = "Buscando direcciones...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Muted
                        )
                    }
                }

                is EstadoUbicacion.ConSugerencias -> {
                    ListaSugerenciasDireccion(
                        sugerencias = estado.sugerencias,
                        onSugerenciaElegida = onSugerenciaElegida,
                        onGeocodificarDireccionEscrita = onGeocodificarDireccionEscrita
                    )
                }

                is EstadoUbicacion.SinResultados -> {
                    BannerEstadoUbicacion(
                        titulo = "Sin sugerencias para \"${estado.consulta}\"",
                        mensaje = "Puedes intentar ubicar la dirección exacta tal como la escribiste.",
                        fondo = Color.White,
                        borde = Line,
                        colorAcento = Ink,
                        textoAccion = "Buscar dirección exacta",
                        onAccion = onGeocodificarDireccionEscrita
                    )
                }

                is EstadoUbicacion.PendienteConfirmacion -> {
                    TarjetaConfirmacionUbicacion(
                        ubicacion = estado.ubicacionCandidata,
                        onConfirmar = onConfirmarUbicacion,
                        onCancelar = onCancelar
                    )
                }

                is EstadoUbicacion.ErrorRed -> {
                    BannerEstadoUbicacion(
                        titulo = "Error de conexión",
                        mensaje = estado.mensaje,
                        fondo = RedSoft,
                        borde = Red.copy(alpha = 0.35f),
                        colorAcento = Red,
                        textoAccion = "Reintentar",
                        onAccion = onReintentar
                    )
                }

                is EstadoUbicacion.LimiteExcedido -> {
                    BannerEstadoUbicacion(
                        titulo = "Límite diario alcanzado (429)",
                        mensaje = estado.mensaje,
                        fondo = YellowSoft,
                        borde = YellowInk.copy(alpha = 0.3f),
                        colorAcento = YellowInk,
                        textoAccion = "Reintentar",
                        onAccion = onReintentar
                    )
                }

                is EstadoUbicacion.ClaveInvalidaONoPermitida -> {
                    BannerEstadoUbicacion(
                        titulo = "Acceso no autorizado (${estado.codigoHttp})",
                        mensaje = estado.mensaje,
                        fondo = RedSoft,
                        borde = Red.copy(alpha = 0.35f),
                        colorAcento = Red,
                        textoAccion = if (estado.codigoHttp == 403) {
                            "Probar dirección exacta"
                        } else {
                            "Reintentar"
                        },
                        onAccion = if (estado.codigoHttp == 403) {
                            onGeocodificarDireccionEscrita
                        } else {
                            onReintentar
                        }
                    )
                }

                is EstadoUbicacion.Confirmada -> {
                    TarjetaUbicacionConfirmada(
                        ubicacion = estado.ubicacion,
                        etiqueta = "Ubicación confirmada",
                        tonalidad = StatusTone.Green
                    )
                }
            }
        }
    }
}

@Composable
private fun ListaSugerenciasDireccion(
    sugerencias: List<SugerenciaDireccion>,
    onSugerenciaElegida: (SugerenciaDireccion) -> Unit,
    onGeocodificarDireccionEscrita: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            color = Color.White,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, Line),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                sugerencias.forEachIndexed { index, sugerencia ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSugerenciaElegida(sugerencia) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .background(VioletSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = PulziIcons.MapPin,
                                contentDescription = null,
                                tint = Violet,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sugerencia.nombre,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!sugerencia.categoria.isNullOrBlank()) {
                                Text(
                                    text = sugerencia.categoria.replace('_', ' '),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Muted,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                        Icon(
                            imageVector = PulziIcons.ChevronRight,
                            contentDescription = null,
                            tint = Muted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (index < sugerencias.lastIndex) {
                        HorizontalDivider(thickness = 1.dp, color = Line)
                    }
                }
            }
        }

        TextButton(
            onClick = onGeocodificarDireccionEscrita,
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
            modifier = Modifier.align(Alignment.End)
        ) {
            Text(
                text = "¿No aparece? Buscar dirección exacta",
                style = MaterialTheme.typography.labelMedium,
                color = Violet
            )
        }
    }
}

@Composable
fun TarjetaConfirmacionUbicacion(
    ubicacion: UbicacionEvento,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.5.dp, Violet),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PulziStatusPill(
                    text = "Pendiente de confirmación",
                    tone = StatusTone.Purple
                )
            }

            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(VioletSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = PulziIcons.MapPin,
                        contentDescription = null,
                        tint = Violet,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ubicacion.direccionLegible,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = formatearCoordenadas(ubicacion.latitud, ubicacion.longitud),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 11.sp,
                        color = Muted
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCancelar,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, Line),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onConfirmar,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Violet,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = PulziIcons.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Confirmar", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun TarjetaUbicacionConfirmada(
    ubicacion: UbicacionEvento?,
    etiqueta: String,
    tonalidad: StatusTone,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, if (ubicacion != null) Green.copy(alpha = 0.4f) else Line),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(if (ubicacion != null) GreenSoft else SurfaceWarm),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (ubicacion != null) PulziIcons.Check else PulziIcons.MapPin,
                    contentDescription = null,
                    tint = if (ubicacion != null) Green else Muted,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                PulziStatusPill(text = etiqueta, tone = tonalidad)
                Text(
                    text = ubicacion?.direccionLegible ?: "Sin dirección registrada en el establecimiento",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (ubicacion != null) Ink else Muted
                )
                if (ubicacion != null) {
                    Text(
                        text = formatearCoordenadas(ubicacion.latitud, ubicacion.longitud),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 11.sp,
                        color = Muted
                    )
                }
            }
        }
    }
}

@Composable
private fun BannerEstadoUbicacion(
    titulo: String,
    mensaje: String,
    fondo: Color,
    borde: Color,
    colorAcento: Color,
    textoAccion: String,
    onAccion: () -> Unit
) {
    Surface(
        color = fondo,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, borde),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = PulziIcons.AlertCircle,
                    contentDescription = null,
                    tint = colorAcento,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorAcento
                    )
                    Text(
                        text = mensaje,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.sp,
                        color = Ink
                    )
                }
            }
            OutlinedButton(
                onClick = onAccion,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, colorAcento.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colorAcento),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = PulziIcons.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(text = textoAccion, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private fun formatearCoordenadas(latitud: Double, longitud: Double): String =
    String.format(Locale.US, "Coordenadas: %.5f, %.5f", latitud, longitud)
