package com.example.pulzy.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pulzy.ui.theme.*

@Composable
fun LoginScreen(
    onLogin: (String, String) -> Unit,
    onNavigateToRegister: () -> Unit,
    error: String? = null,
    info: String? = null,
    onForgotPassword: ((String) -> Unit)? = null,
    busy: Boolean = false,
    modifier: Modifier = Modifier,
    initialCorreo: String = "",
    initialPassword: String = ""
) {
    var correo by rememberSaveable { mutableStateOf(initialCorreo) }
    var password by rememberSaveable { mutableStateOf(initialPassword) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Paper)
            .verticalScroll(rememberScrollState())
            .safeDrawingPadding()
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Cabecera PULZI. estilo Figma
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PulziBrandMark(fontSize = 28.sp)
            PulziStatusPill(text = "ESTUDIANTE", tone = StatusTone.Purple)
        }

        // Títulos con punto de acento amarillo
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "LA PAZ, BOLIVIA · A TU RITMO",
                color = Violet,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp
            )
            Text(
                text = buildAnnotatedString {
                    append("Inicio de sesión ")
                    withStyle(SpanStyle(color = AccentDot)) { append("•") }
                },
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                letterSpacing = (-0.8).sp
            )
            Text(
                text = "Bienvenido de vuelta. Descubre eventos y planes con tu comunidad universitaria.",
                fontSize = 14.sp,
                color = Muted,
                lineHeight = 20.sp
            )
        }

        // Tarjeta blanca limpia con borde Line
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Line),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PulziField(
                    value = correo,
                    onValueChange = { correo = it },
                    label = "Correo electrónico",
                    placeholder = "tu@universidad.edu"
                )

                PulziField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Contraseña",
                    placeholder = "Ingresa tu contraseña",
                    isPassword = true
                )

                if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
                if (info != null) Text(info, color = Violet, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))

                PulziButton(
                    text = if (busy) "Ingresando…" else "Entrar  →",
                    onClick = { onLogin(correo, password) },
                    variant = PulziButtonVariant.Primary,
                    enabled = !busy
                )

                if (onForgotPassword != null) {
                    TextButton(
                        onClick = { onForgotPassword(correo) },
                        enabled = !busy,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = "¿Olvidaste tu contraseña?",
                            color = Violet,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Navegación hacia Registro
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "¿No tienes una cuenta?",
                color = Muted,
                fontSize = 14.sp
            )
            TextButton(onClick = onNavigateToRegister) {
                Text(
                    text = "Crear cuenta",
                    color = Violet,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(Modifier.weight(1f, fill = false))

        // Banner informativo estilo Figma (.saved-banner)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(VioletSoft)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = PulziIcons.Shield,
                contentDescription = null,
                tint = Violet,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Hecho para estudiantes de La Paz",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Violet
                )
                Text(
                    text = "Planes reales, música y cultura universitaria sin complicaciones.",
                    fontSize = 12.sp,
                    color = Ink.copy(alpha = 0.78f),
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
fun RegisterScreen(
    onRegister: (String, String, String, String, Set<String>) -> Unit,
    onNavigateToLogin: () -> Unit,
    error: String? = null,
    busy: Boolean = false,
    modifier: Modifier = Modifier,
    initialNombre: String = "",
    initialCorreo: String = "",
    initialPassword: String = "",
    initialUniversidad: String = "UMSA",
    initialTemas: Set<String> = setOf("Música", "Cultura", "Comunidad")
) {
    var nombre by rememberSaveable { mutableStateOf(initialNombre) }
    var correo by rememberSaveable { mutableStateOf(initialCorreo) }
    var password by rememberSaveable { mutableStateOf(initialPassword) }
    var universidad by rememberSaveable { mutableStateOf(initialUniversidad) }

    val availableTemas = listOf(
        "Música",
        "Cultura",
        "Comunidad",
        "Deportes",
        "Tecnología",
        "Arte y Diseño",
        "Vida Nocturna",
        "Estudio y Talleres"
    )

    var selectedTemas by rememberSaveable { mutableStateOf(initialTemas) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Paper)
            .verticalScroll(rememberScrollState())
            .safeDrawingPadding()
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Cabecera PULZI.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PulziBrandMark(fontSize = 28.sp)
            PulziStatusPill(text = "REGISTRO", tone = StatusTone.Purple)
        }

        // Títulos
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "REGISTRO DE ESTUDIANTE",
                color = Violet,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp
            )
            Text(
                text = buildAnnotatedString {
                    append("Crear cuenta ")
                    withStyle(SpanStyle(color = AccentDot)) { append("•") }
                },
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                letterSpacing = (-0.8).sp
            )
            Text(
                text = "Crea tu perfil universitario para descubrir planes y eventos a tu medida.",
                fontSize = 14.sp,
                color = Muted,
                lineHeight = 20.sp
            )
        }

        // Tarjeta con formulario estilo Figma
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Line),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PulziField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = "Nombre",
                    placeholder = "Tu nombre o apodo universitario"
                )

                PulziField(
                    value = correo,
                    onValueChange = { correo = it },
                    label = "Correo electrónico",
                    placeholder = "tu@universidad.edu"
                )

                PulziField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Contraseña",
                    placeholder = "Crea tu contraseña",
                    isPassword = true
                )

                PulziField(
                    value = universidad,
                    onValueChange = { universidad = it },
                    label = "Universidad (opcional)",
                    placeholder = "Ej. UMSA, UCB, UPB, UNIFRANZ..."
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tus intereses",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
                        Text(
                            text = "${selectedTemas.size} elegidos",
                            fontSize = 11.sp,
                            color = Muted
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableTemas.forEach { tema ->
                            val isSelected = selectedTemas.contains(tema)
                            Surface(
                                color = if (isSelected) Violet else Color.White,
                                contentColor = if (isSelected) Color.White else Ink,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, if (isSelected) Violet else Line),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        selectedTemas = if (isSelected) {
                                            selectedTemas - tema
                                        } else {
                                            selectedTemas + tema
                                        }
                                    }
                            ) {
                                Text(
                                    text = tema,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))

                PulziButton(
                    text = if (busy) "Creando cuenta…" else "Continuar  →",
                    onClick = { onRegister(correo, password, nombre, universidad, selectedTemas) },
                    variant = PulziButtonVariant.Primary,
                    enabled = !busy
                )
            }
        }

        // Navegación hacia Login
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "¿Ya tienes cuenta?",
                color = Muted,
                fontSize = 14.sp
            )
            TextButton(onClick = onNavigateToLogin) {
                Text(
                    text = "Ya tengo cuenta",
                    color = Violet,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(Modifier.height(4.dp))
    }
}

@Preview(name = "Inicio de sesión - Texto inventado", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun LoginScreenSamplePreview() {
    PulzyTheme {
        LoginScreen(
            onLogin = { _, _ -> },
            onNavigateToRegister = {},
            initialCorreo = "matias@umsa.bo",
            initialPassword = "pulzi2026"
        )
    }
}

@Preview(name = "Inicio de sesión - Vacío", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun LoginScreenEmptyPreview() {
    PulzyTheme {
        LoginScreen(
            onLogin = { _, _ -> },
            onNavigateToRegister = {},
            initialCorreo = "",
            initialPassword = ""
        )
    }
}

@Preview(name = "Registro - Texto inventado", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun RegisterScreenSamplePreview() {
    PulzyTheme {
        RegisterScreen(
            onRegister = { _, _, _, _, _ -> },
            onNavigateToLogin = {},
            initialNombre = "Camila Flores",
            initialCorreo = "camila@umsa.bo",
            initialPassword = "lapaz2026",
            initialUniversidad = "UPB",
            initialTemas = setOf("Música", "Cultura", "Comunidad")
        )
    }
}
