package com.example.pulzy.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.pulzy.R
import com.example.pulzy.model.DemoEvents
import com.example.pulzy.model.PerfilCuenta
import com.example.pulzy.model.VerificationStatus
import com.example.pulzy.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ProfileScreen(
    usuario: PerfilCuenta,
    onUpdateLikedTopics: (Set<String>) -> Unit,
    onPhotoSelected: (String) -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onRequestVerification: (String) -> Unit,
    onReviewVerification: (Boolean) -> Unit,
    groupCount: Int = 0,
    planCount: Int = 0,
    error: String? = null,
    onNavigateToSavedEvents: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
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
                    context.contentResolver.openInputStream(uri.toUri())?.use(BitmapFactory::decodeStream)
                }.getOrNull()
            }
        }
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { onPhotoSelected(it.toString()) }
    }
    val userInitials = remember(usuario.nombre) { extractInitials(usuario.nombre) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Paper)
    ) {
        PulziTopBar(
            title = "Perfil",
            userInitials = userInitials
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Cabecera centrada estilo Figma (.profile-head)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(GoldAvatar)
                        .border(3.dp, GoldAvatar, CircleShape)
                        .padding(3.dp)
                        .clip(CircleShape)
                        .clickable { photoPicker.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    val currentPhoto = photo
                    if (currentPhoto != null) {
                        Image(
                            bitmap = currentPhoto.asImageBitmap(),
                            contentDescription = "Foto de perfil",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.venom),
                            contentDescription = stringResource(R.string.foto_perfil_venom),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = usuario.nombre,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                        letterSpacing = (-0.4).sp
                    )
                    Text(
                        text = "${usuario.universidad} · La Paz, Bolivia",
                        fontSize = 13.sp,
                        color = Muted
                    )
                    if (usuario.correo.isNotBlank()) {
                        Text(
                            text = usuario.correo,
                            fontSize = 12.sp,
                            color = Violet,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ID para invitaciones: ${usuario.id}",
                        color = Muted,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    TextButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("ID de usuario", usuario.id))
                            if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
                                Toast.makeText(context, "ID copiado", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = usuario.id.isNotBlank()
                    ) {
                        Text("Copiar ID")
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
                Text("Solicitud de verificación universitaria", fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    when (usuario.verificacion) {
                        VerificationStatus.NONE -> "Sin solicitud"
                        VerificationStatus.PENDING -> "Solicitud pendiente"
                        VerificationStatus.APPROVED -> "Solicitud marcada como aprobada; este estado no comprueba el correo"
                        VerificationStatus.REJECTED -> "Solicitud rechazada"
                    },
                    color = Ink
                )
                PulziField(correoUniversitario, { correoUniversitario = it }, "Correo universitario")
                PulziButton("Solicitar verificación", { onRequestVerification(correoUniversitario) })
                if (usuario.verificacion == VerificationStatus.PENDING) {
                    Text("Tu solicitud está pendiente de revisión. Enviarla no comprueba el correo.", color = Ink)
                }
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
            }
        }


            // Sección interactiva de intereses estilo Figma (.interest-list)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PulziSectionTitle(
                    title = "Tus intereses",
                    actionText = "${userLikedTopics.size} activos"
                )
                Text(
                    text = "Toca tus temas preferidos para personalizar tu pantalla de Inicio:",
                    fontSize = 12.sp,
                    color = Muted
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DemoEvents.topics.forEach { topic ->
                        val isSelected = userLikedTopics.contains(topic)
                        Surface(
                            color = if (isSelected) VioletSoft else Color.White,
                            contentColor = if (isSelected) Violet else Muted,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) Violet.copy(alpha = 0.35f) else Line
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    val updated = if (isSelected) {
                                        userLikedTopics - topic
                                    } else {
                                        userLikedTopics + topic
                                    }
                                    onUpdateLikedTopics(updated)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = PulziIcons.Check,
                                        contentDescription = null,
                                        tint = Violet,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = topic,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Fila de estadísticas estilo Figma (.profile-stats)
            Column {
                HorizontalDivider(thickness = 1.dp, color = Line)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    ProfileStatItem(value = "${savedEventIds.size}", label = "Guardados")
                    ProfileStatItem(value = "$groupCount", label = "Grupos")
                    ProfileStatItem(value = "$planCount", label = "Planes")
                }
                HorizontalDivider(thickness = 1.dp, color = Line)
            }

            // Lista de menú estilo Figma (.menu-list)
            Column(modifier = Modifier.fillMaxWidth()) {
                ProfileMenuItem(
                    icon = PulziIcons.Bookmark,
                    title = "Eventos guardados",
                    badgeText = "${savedEventIds.size}",
                    onClick = onNavigateToSavedEvents
                )
                HorizontalDivider(thickness = 1.dp, color = Line)
                ProfileMenuItem(
                    icon = PulziIcons.User,
                    title = "Cambiar foto de perfil",
                    onClick = { photoPicker.launch("image/*") }
                )
                HorizontalDivider(thickness = 1.dp, color = Line)
            }

            // Botón de Cerrar Sesión estilo Figma (.outline)
            OutlinedButton(
                onClick = onLogout,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = Red
                ),
                border = BorderStroke(1.dp, Line),
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = PulziIcons.Logout,
                    contentDescription = null,
                    tint = Red,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Cerrar sesión",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Red
                )
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ProfileStatItem(value: String, label: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Ink
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = Muted
        )
    }
}

@Composable
private fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Ink,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Ink,
            modifier = Modifier.weight(1f)
        )
        if (badgeText != null) {
            PulziStatusPill(text = badgeText, tone = StatusTone.Purple)
        }
        Icon(
            imageVector = PulziIcons.ChevronRight,
            contentDescription = null,
            tint = Muted,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Preview(name = "ProfileScreen Preview", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ProfileScreenPreview() {
    PulzyTheme {
        ProfileScreen(
            usuario = PerfilCuenta(nombre = "María Rivera", universidad = "UMSA")
                ,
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
