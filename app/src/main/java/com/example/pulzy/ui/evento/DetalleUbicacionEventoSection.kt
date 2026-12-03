package com.example.pulzy.ui.evento

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pulzy.model.UbicacionEvento
import com.example.pulzy.ui.PulziIcons
import com.example.pulzy.ui.theme.Ink
import com.example.pulzy.ui.theme.Line
import com.example.pulzy.ui.theme.Muted
import com.example.pulzy.ui.theme.Paper
import com.example.pulzy.ui.theme.PulzyTheme
import com.example.pulzy.ui.theme.Violet
import com.example.pulzy.ui.theme.VioletSoft

/**
 * Sección de ubicación en el detalle del evento (stateless / state hoisting).
 * Muestra el nombre del lugar, la dirección legible guardada y el botón "Cómo llegar"
 * con el ícono de pin del diseño PULZI.
 *
 * No conoce Intents ni servicios de red: delega la acción al callback [onComoLlegarClick].
 */
@Composable
fun DetalleUbicacionEventoSection(
    nombreLugar: String,
    ubicacion: UbicacionEvento?,
    onComoLlegarClick: (UbicacionEvento) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, Line),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(VioletSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = PulziIcons.MapPin,
                        contentDescription = null,
                        tint = Violet,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = nombreLugar,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Text(
                        text = ubicacion?.direccionLegible ?: "Dirección por confirmar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted
                    )
                }
            }

            if (ubicacion != null) {
                OutlinedButton(
                    onClick = { onComoLlegarClick(ubicacion) },
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, Violet.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = VioletSoft.copy(alpha = 0.45f),
                        contentColor = Violet
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = PulziIcons.MapPin,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Cómo llegar",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Preview(name = "Detalle ubicación con coordenadas", showBackground = true, widthDp = 360)
@Composable
private fun DetalleUbicacionConCoordenadasPreview() {
    PulzyTheme {
        Box(
            modifier = Modifier
                .background(Paper)
                .padding(16.dp)
        ) {
            DetalleUbicacionEventoSection(
                nombreLugar = "Terraza 16 · Terraza principal",
                ubicacion = UbicacionEvento(
                    latitud = -16.5082,
                    longitud = -68.1289,
                    direccionLegible = "Av. 20 de Octubre 2164, Sopocachi, La Paz"
                ),
                onComoLlegarClick = {}
            )
        }
    }
}

@Preview(name = "Detalle ubicación sin coordenadas", showBackground = true, widthDp = 360)
@Composable
private fun DetalleUbicacionSinCoordenadasPreview() {
    PulzyTheme {
        Box(
            modifier = Modifier
                .background(Paper)
                .padding(16.dp)
        ) {
            DetalleUbicacionEventoSection(
                nombreLugar = "Terraza principal",
                ubicacion = null,
                onComoLlegarClick = {}
            )
        }
    }
}
