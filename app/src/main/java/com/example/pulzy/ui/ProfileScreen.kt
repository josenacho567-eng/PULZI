package com.example.pulzy.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pulzy.model.DemoEvents
import com.example.pulzy.model.Usuario
import com.example.pulzy.model.VerificationStatus
import com.example.pulzy.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ProfileScreen(
    usuario: Usuario,
    onUpdateLikedTopics: (Set<String>) -> Unit,
    onPhotoSelected: (String) -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onRequestVerification: (String) -> Unit,
    onReviewVerification: (Boolean) -> Unit,
    error: String? = null,
    onNavigateToSavedEvents: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val userLikedTopics = usuario.temas
    val savedEventIds = usuario.eventosGuardados
    var nombre by remember(usuario.id) { mutableStateOf(usuario.nombre) }
    var universidad by remember(usuario.id) { mutableStateOf(usuario.universidad) }
    var correoUniversitario by remember(usuario.id) { mutableStateOf(usuario.correoUniversitario.orEmpty()) }
    val context = LocalContext.current
    val photo by produceState<Bitmap?>(initialValue = null, usuario.fotoUri) {
        value = withContext(Dispatchers.IO) {
            usuario.fotoUri?.let { uri ->
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(uri))?.use(BitmapFactory::decodeStream)
                }.getOrNull()
            }
        }
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onPhotoSelected(uri.toString())
    }
    Page(modifier = modifier) {
        Heading(
            title = "Tu espacio PULZI",
            subtitle = "Gestiona tus preferencias universitarias y eventos guardados."
        )

        // Tarjeta Perfil de Usuario
        Card(
            colors = CardDefaults.cardColors(containerColor = Violet),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(color = Yellow, shape = RoundedCornerShape(18.dp)) {
                        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                            val currentPhoto = photo
                            if (currentPhoto != null) {
                                Image(currentPhoto.asImageBitmap(), "Foto de perfil",
                                    Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            } else {
                                Text(usuario.nombre.take(1).uppercase(), fontSize = 32.sp, color = Ink)
                            }
                        }
                    }

                    Column {
                        Text(
                            text = usuario.nombre,
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "La Paz, Bolivia · ${usuario.universidad}",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 13.sp
                        )
                    }
                }
                Text("ID para invitaciones: ${usuario.id}", color = Color.White, fontSize = 12.sp)
                TextButton(onClick = { photoPicker.launch("image/*") }) {
                    Text("Cambiar foto", color = Yellow, fontWeight = FontWeight.Bold)
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Editar perfil", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                PulziField(nombre, { nombre = it }, "Nombre")
                PulziField(universidad, { universidad = it }, "Universidad")
                PulziButton("Guardar cambios", { onUpdateProfile(nombre, universidad) })
                HorizontalDivider()
                Text("Verificación universitaria (demostración)", fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    when (usuario.verificacion) {
                        VerificationStatus.NONE -> "Sin solicitud"
                        VerificationStatus.PENDING -> "Solicitud pendiente"
                        VerificationStatus.APPROVED -> "Aprobada en esta demostración; el correo no fue comprobado"
                        VerificationStatus.REJECTED -> "Rechazada en esta demostración"
                    },
                    color = Ink
                )
                PulziField(correoUniversitario, { correoUniversitario = it }, "Correo universitario")
                PulziButton("Solicitar verificación", { onRequestVerification(correoUniversitario) })
                if (usuario.verificacion == VerificationStatus.PENDING) {
                    Text("Acción de demostración: decide la solicitud localmente.", color = Ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onReviewVerification(true) }) { Text("Aprobar demo") }
                        TextButton(onClick = { onReviewVerification(false) }) { Text("Rechazar demo") }
                    }
                }
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
            }
        }

        // Tarjeta Resumen de Eventos Guardados
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Ink.copy(alpha = 0.1f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "★ Mis eventos guardados",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Ink
                    )
                    Text(
                        text = "Tienes ${savedEventIds.size} plan(es) guardado(s)",
                        fontSize = 13.sp,
                        color = Ink.copy(alpha = 0.7f)
                    )
                }

                Button(
                    onClick = onNavigateToSavedEvents,
                    colors = ButtonDefaults.buttonColors(containerColor = Yellow, contentColor = Ink),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Ver guardados", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // Selección Interactiva de Temas Favoritos
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Ink.copy(alpha = 0.1f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Tus temas de interés",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Ink
                    )
                    Text(
                        text = "Selecciona tus temas preferidos para personalizar tu pantalla de Inicio:",
                        fontSize = 13.sp,
                        color = Ink.copy(alpha = 0.7f)
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DemoEvents.topics.forEach { topic ->
                        val isSelected = userLikedTopics.contains(topic)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                val updated = if (isSelected) {
                                    userLikedTopics - topic
                                } else {
                                    userLikedTopics + topic
                                }
                                onUpdateLikedTopics(updated)
                            },
                            label = {
                                Text(
                                    text = topic,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Violet,
                                selectedLabelColor = Color.White,
                                containerColor = Cream,
                                labelColor = Ink
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = if (isSelected) Violet else Ink.copy(alpha = 0.15f),
                                selectedBorderColor = Violet,
                                borderWidth = 1.dp
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Botón de Cerrar Sesión
        Button(
            onClick = onLogout,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Violet),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, Violet),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Cerrar sesión (Volver al ingreso)", fontWeight = FontWeight.Bold)
        }

        HorizontalDivider(color = Ink.copy(alpha = 0.1f))

    }
}

@Preview(name = "ProfileScreen Preview", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ProfileScreenPreview() {
    PulzyTheme {
        ProfileScreen(
            usuario = Usuario(temas = setOf("Música", "Cultura", "Comunidad"), eventosGuardados = setOf("evt_1")),
            onUpdateLikedTopics = {},
            onPhotoSelected = {},
            onUpdateProfile = { _, _ -> },
            onRequestVerification = {},
            onReviewVerification = {},
            onNavigateToSavedEvents = {},
            onLogout = {}
        )
    }
}
