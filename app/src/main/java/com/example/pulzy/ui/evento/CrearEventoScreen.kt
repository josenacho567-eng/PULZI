package com.example.pulzy.ui.evento

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pulzy.model.SugerenciaDireccion
import com.example.pulzy.model.UbicacionEvento
import com.example.pulzy.ui.PulziIcons
import com.example.pulzy.ui.theme.Green
import com.example.pulzy.ui.theme.Ink
import com.example.pulzy.ui.theme.Line
import com.example.pulzy.ui.theme.Muted
import com.example.pulzy.ui.theme.Paper
import com.example.pulzy.ui.theme.PulzyTheme
import com.example.pulzy.ui.theme.Violet
import com.example.pulzy.ui.theme.Yellow
import com.example.pulzy.ui.ubicacion.EstadoUbicacion
import com.example.pulzy.ui.ubicacion.EventoUbicacionUi
import com.example.pulzy.ui.ubicacion.UbicacionEventoUiState
import com.example.pulzy.ui.ubicacion.UbicacionEventoViewModel
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Punto de entrada con estado conectado al [UbicacionEventoViewModel].
 * Recolecta `uiState` y los eventos efímeros (`eventos`) para mostrar errores en un Snackbar
 * sin repetirlos al rotar la pantalla.
 */
@Composable
fun CrearEventoRoute(
    formState: CrearEventoFormState,
    ubicacionViewModel: UbicacionEventoViewModel,
    onFormStateChange: (CrearEventoFormState) -> Unit,
    onGuardarBorrador: (CrearEventoFormState, UbicacionEvento?) -> Unit,
    onPublicarEvento: (CrearEventoFormState, UbicacionEvento) -> Unit,
    onVolver: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ubicacionState by ubicacionViewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ubicacionViewModel) {
        ubicacionViewModel.eventos.collect { evento ->
            when (evento) {
                is EventoUbicacionUi.MostrarError -> {
                    snackbarHostState.showSnackbar(evento.mensaje)
                }
            }
        }
    }

    CrearEventoScreen(
        formState = formState,
        ubicacionState = ubicacionState,
        snackbarHostState = snackbarHostState,
        onTituloChange = { onFormStateChange(formState.copy(titulo = it)) },
        onDescripcionChange = { onFormStateChange(formState.copy(descripcion = it)) },
        onFechaChange = { onFormStateChange(formState.copy(fecha = it)) },
        onHoraChange = { onFormStateChange(formState.copy(hora = it)) },
        onLugarDescriptivoChange = { onFormStateChange(formState.copy(lugarDescriptivo = it)) },
        onCupoChange = { onFormStateChange(formState.copy(cupo = it.filter(Char::isDigit))) },
        onPrecioChange = { onFormStateChange(formState.copy(precioPorPersona = it)) },
        onEsAlAireLibreChange = { onFormStateChange(formState.copy(esAlAireLibre = it)) },
        onUsarUbicacionDistintaCambiado = ubicacionViewModel::onUsarUbicacionDistintaCambiado,
        onTextoBusquedaCambiado = ubicacionViewModel::onTextoCambiado,
        onSugerenciaElegida = ubicacionViewModel::onSugerenciaElegida,
        onGeocodificarDireccionEscrita = ubicacionViewModel::onGeocodificarDireccionEscrita,
        onConfirmarUbicacion = ubicacionViewModel::onConfirmarUbicacion,
        onCancelarUbicacion = ubicacionViewModel::onCancelar,
        onReintentarUbicacion = ubicacionViewModel::onReintentar,
        onGuardarBorrador = { onGuardarBorrador(formState, ubicacionState.ubicacionConfirmada) },
        onPublicarEvento = {
            ubicacionState.ubicacionConfirmada?.let { ubicacion ->
                onPublicarEvento(formState, ubicacion)
            }
        },
        onVolver = onVolver,
        modifier = modifier
    )
}

/**
 * Pantalla "Crear / Editar evento" completamente stateless (state hoisting).
 * Sigue el diseño PULZI BUSINESS de Figma con encabezado oscuro, contenido desplazable
 * y botones de acción fijos abajo.
 */
@Composable
fun CrearEventoScreen(
    formState: CrearEventoFormState,
    ubicacionState: UbicacionEventoUiState,
    onTituloChange: (String) -> Unit,
    onDescripcionChange: (String) -> Unit,
    onFechaChange: (String) -> Unit,
    onHoraChange: (String) -> Unit,
    onLugarDescriptivoChange: (String) -> Unit,
    onCupoChange: (String) -> Unit,
    onPrecioChange: (String) -> Unit,
    onUsarUbicacionDistintaCambiado: (Boolean) -> Unit,
    onTextoBusquedaCambiado: (String) -> Unit,
    onSugerenciaElegida: (SugerenciaDireccion) -> Unit,
    onGeocodificarDireccionEscrita: () -> Unit,
    onConfirmarUbicacion: () -> Unit,
    onCancelarUbicacion: () -> Unit,
    onReintentarUbicacion: () -> Unit,
    onGuardarBorrador: () -> Unit,
    onPublicarEvento: () -> Unit,
    modifier: Modifier = Modifier,
    onEsAlAireLibreChange: (Boolean) -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onVolver: (() -> Unit)? = null
) {
    val ubicacionLista = !ubicacionState.usarUbicacionDistinta ||
        ubicacionState.estado is EstadoUbicacion.Confirmada
    val habilitarPublicar = formState.puedePublicar &&
        ubicacionState.ubicacionConfirmada != null &&
        ubicacionLista

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = Paper,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            PulziBusinessHeader(
                titulo = if (formState.esEdicion) "Editar evento" else "Crear evento",
                inicialesLocal = formState.establecimientoIniciales,
                onVolver = onVolver
            )
        },
        bottomBar = {
            BarraAccionesEvento(
                habilitarPublicar = habilitarPublicar,
                onGuardarBorrador = onGuardarBorrador,
                onPublicarEvento = onPublicarEvento
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CampoFormularioEvento(
                etiqueta = "Título del evento",
                valor = formState.titulo,
                onValorChange = onTituloChange,
                placeholder = "Ej. Jazz al atardecer"
            )

            CampoFormularioEvento(
                etiqueta = "Descripción",
                valor = formState.descripcion,
                onValorChange = onDescripcionChange,
                placeholder = "Sesión íntima con músicos locales y menú especial.",
                multilinea = true
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Fecha y hora",
                    style = MaterialTheme.typography.labelLarge,
                    color = Ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CampoTextoPulzi(
                        valor = formState.fecha,
                        onValorChange = onFechaChange,
                        placeholder = "AAAA-MM-DD",
                        iconoInicial = PulziIcons.Calendar,
                        modifier = Modifier.weight(1f)
                    )
                    CampoTextoPulzi(
                        valor = formState.hora,
                        onValorChange = onHoraChange,
                        placeholder = "18:30",
                        iconoInicial = PulziIcons.Clock,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            CampoFormularioEvento(
                etiqueta = "Lugar (referencia interna)",
                valor = formState.lugarDescriptivo,
                onValorChange = onLugarDescriptivoChange,
                placeholder = "Ej. Terraza principal",
                iconoInicial = PulziIcons.MapPin
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CampoFormularioEvento(
                    etiqueta = "Cupo",
                    valor = formState.cupo,
                    onValorChange = onCupoChange,
                    placeholder = "48",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
                CampoFormularioEvento(
                    etiqueta = "Precio / persona",
                    valor = formState.precioPorPersona,
                    onValorChange = onPrecioChange,
                    placeholder = "Bs 60",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                color = Color.White,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Es un evento al aire libre",
                            style = MaterialTheme.typography.labelLarge,
                            color = Ink
                        )
                        Text(
                            text = "Permite mostrar el pronóstico del clima a los asistentes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Muted
                        )
                    }
                    Switch(
                        checked = formState.esAlAireLibre,
                        onCheckedChange = onEsAlAireLibreChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Violet,
                            uncheckedThumbColor = Muted,
                            uncheckedTrackColor = Line
                        )
                    )
                }
            }

            TarjetaEstablecimientoResponsable(
                iniciales = formState.establecimientoIniciales,
                nombre = formState.establecimientoNombre,
                zona = formState.establecimientoZona
            )

            SeccionUbicacionEvento(
                uiState = ubicacionState,
                onUsarUbicacionDistintaCambiado = onUsarUbicacionDistintaCambiado,
                onTextoBusquedaCambiado = onTextoBusquedaCambiado,
                onSugerenciaElegida = onSugerenciaElegida,
                onGeocodificarDireccionEscrita = onGeocodificarDireccionEscrita,
                onConfirmarUbicacion = onConfirmarUbicacion,
                onCancelar = onCancelarUbicacion,
                onReintentar = onReintentarUbicacion
            )

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun PulziBusinessHeader(
    titulo: String,
    inicialesLocal: String,
    modifier: Modifier = Modifier,
    onVolver: (() -> Unit)? = null
) {
    Surface(
        color = Ink,
        contentColor = Color.White,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (onVolver != null) {
                    IconButton(
                        onClick = onVolver,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = PulziIcons.ChevronLeft,
                            contentDescription = "Volver",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Column {
                    Text(
                        text = "PULZI BUSINESS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Yellow,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(Yellow),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = inicialesLocal,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink
                )
            }
        }
    }
}

@Composable
private fun CampoFormularioEvento(
    etiqueta: String,
    valor: String,
    onValorChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    iconoInicial: ImageVector? = null,
    multilinea: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelLarge,
            color = Ink
        )
        CampoTextoPulzi(
            valor = valor,
            onValorChange = onValorChange,
            placeholder = placeholder,
            iconoInicial = iconoInicial,
            multilinea = multilinea,
            keyboardType = keyboardType
        )
    }
}

@Composable
private fun CampoTextoPulzi(
    valor: String,
    onValorChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    iconoInicial: ImageVector? = null,
    multilinea: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onValorChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = !multilinea,
        minLines = if (multilinea) 3 else 1,
        maxLines = if (multilinea) 5 else 1,
        shape = MaterialTheme.shapes.small,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        leadingIcon = iconoInicial?.let { icono ->
            {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = Muted,
                    modifier = Modifier.size(18.dp)
                )
            }
        },
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = Muted.copy(alpha = 0.75f)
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
}

@Composable
private fun TarjetaEstablecimientoResponsable(
    iniciales: String,
    nombre: String,
    zona: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Establecimiento responsable",
            style = MaterialTheme.typography.labelLarge,
            color = Ink
        )
        Surface(
            color = Color.White,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, Line),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(Ink),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = iniciales,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Yellow
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = nombre,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Text(
                        text = zona,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted
                    )
                }
                Icon(
                    imageVector = PulziIcons.Check,
                    contentDescription = "Establecimiento seleccionado",
                    tint = Green,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun BarraAccionesEvento(
    habilitarPublicar: Boolean,
    onGuardarBorrador: () -> Unit,
    onPublicarEvento: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.dp, color = Line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onGuardarBorrador,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, Line),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = Ink
                ),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Guardar borrador",
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Button(
                onClick = onPublicarEvento,
                enabled = habilitarPublicar,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Ink,
                    contentColor = Color.White,
                    disabledContainerColor = Ink.copy(alpha = 0.35f),
                    disabledContentColor = Color.White.copy(alpha = 0.8f)
                ),
                contentPadding = PaddingValues(vertical = 13.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Publicar evento",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

// =========================================================================
// VISTAS PREVIAS (@Preview) DE LOS ESTADOS PRINCIPALES
// =========================================================================

private val ubicacionDemoTerraza = UbicacionEvento(
    latitud = -16.5082,
    longitud = -68.1289,
    direccionLegible = "Av. 20 de Octubre 2164, Sopocachi, La Paz"
)

private val formularioDemo = CrearEventoFormState(
    titulo = "Jazz al atardecer",
    descripcion = "Sesión íntima con músicos locales y menú especial.",
    fecha = "24 may.",
    hora = "18:30",
    lugarDescriptivo = "Terraza principal",
    cupo = "48",
    precioPorPersona = "Bs 60",
    establecimientoNombre = "Terraza 16",
    establecimientoIniciales = "T16",
    establecimientoZona = "Sopocachi"
)

@Composable
private fun PreviewWrapper(ubicacionState: UbicacionEventoUiState) {
    PulzyTheme {
        CrearEventoScreen(
            formState = formularioDemo,
            ubicacionState = ubicacionState,
            onTituloChange = {},
            onDescripcionChange = {},
            onFechaChange = {},
            onHoraChange = {},
            onLugarDescriptivoChange = {},
            onCupoChange = {},
            onPrecioChange = {},
            onUsarUbicacionDistintaCambiado = {},
            onTextoBusquedaCambiado = {},
            onSugerenciaElegida = {},
            onGeocodificarDireccionEscrita = {},
            onConfirmarUbicacion = {},
            onCancelarUbicacion = {},
            onReintentarUbicacion = {},
            onGuardarBorrador = {},
            onPublicarEvento = {},
            onVolver = {}
        )
    }
}

@Preview(name = "1. Heredada por defecto", showBackground = true, widthDp = 390, heightDp = 1040)
@Composable
private fun CrearEventoDefaultPreview() {
    PreviewWrapper(
        UbicacionEventoUiState(ubicacionEstablecimiento = ubicacionDemoTerraza)
    )
}

@Preview(name = "2. Cargando sugerencias", showBackground = true, widthDp = 390, heightDp = 1120)
@Composable
private fun CrearEventoCargandoPreview() {
    PreviewWrapper(
        UbicacionEventoUiState(
            ubicacionEstablecimiento = ubicacionDemoTerraza,
            usarUbicacionDistinta = true,
            textoBusqueda = "Plaza Abaroa",
            estado = EstadoUbicacion.Cargando
        )
    )
}

@Preview(name = "3. Con sugerencias", showBackground = true, widthDp = 390, heightDp = 1240)
@Composable
private fun CrearEventoConSugerenciasPreview() {
    PreviewWrapper(
        UbicacionEventoUiState(
            ubicacionEstablecimiento = ubicacionDemoTerraza,
            usarUbicacionDistinta = true,
            textoBusqueda = "Plaza",
            estado = EstadoUbicacion.ConSugerencias(
                listOf(
                    SugerenciaDireccion("Plaza Abaroa, Sopocachi", "park", -16.5082, -68.1289),
                    SugerenciaDireccion("Plaza España, La Paz", "square", -16.5103, -68.1274)
                )
            )
        )
    )
}

@Preview(name = "4. Pendiente de confirmación", showBackground = true, widthDp = 390, heightDp = 1240)
@Composable
private fun CrearEventoConfirmacionPreview() {
    PreviewWrapper(
        UbicacionEventoUiState(
            ubicacionEstablecimiento = ubicacionDemoTerraza,
            usarUbicacionDistinta = true,
            textoBusqueda = "Jardín Japonés, Calacoto",
            estado = EstadoUbicacion.PendienteConfirmacion(
                UbicacionEvento(
                    latitud = -16.5396,
                    longitud = -68.0785,
                    direccionLegible = "Jardín Japonés, Calacoto, La Paz"
                )
            )
        )
    )
}

@Preview(name = "5. Sin resultados", showBackground = true, widthDp = 390, heightDp = 1200)
@Composable
private fun CrearEventoSinResultadosPreview() {
    PreviewWrapper(
        UbicacionEventoUiState(
            ubicacionEstablecimiento = ubicacionDemoTerraza,
            usarUbicacionDistinta = true,
            textoBusqueda = "Calle imaginaria 999",
            estado = EstadoUbicacion.SinResultados("Calle imaginaria 999")
        )
    )
}

@Preview(name = "6. Error de red", showBackground = true, widthDp = 390, heightDp = 1200)
@Composable
private fun CrearEventoErrorRedPreview() {
    PreviewWrapper(
        UbicacionEventoUiState(
            ubicacionEstablecimiento = ubicacionDemoTerraza,
            usarUbicacionDistinta = true,
            textoBusqueda = "Sopocachi",
            estado = EstadoUbicacion.ErrorRed("Sin conexión a internet. Revisa tu red e inténtalo de nuevo.")
        )
    )
}

@Preview(name = "7. Límite excedido (429)", showBackground = true, widthDp = 390, heightDp = 1200)
@Composable
private fun CrearEventoLimiteExcedidoPreview() {
    PreviewWrapper(
        UbicacionEventoUiState(
            ubicacionEstablecimiento = ubicacionDemoTerraza,
            usarUbicacionDistinta = true,
            textoBusqueda = "Sopocachi",
            estado = EstadoUbicacion.LimiteExcedido("Se alcanzó el límite de búsquedas por hoy. Intenta más tarde.")
        )
    )
}

@Preview(name = "8. Clave inválida o 403", showBackground = true, widthDp = 390, heightDp = 1200)
@Composable
private fun CrearEventoClaveInvalidaPreview() {
    PreviewWrapper(
        UbicacionEventoUiState(
            ubicacionEstablecimiento = ubicacionDemoTerraza,
            usarUbicacionDistinta = true,
            textoBusqueda = "Sopocachi",
            estado = EstadoUbicacion.ClaveInvalidaONoPermitida(
                codigoHttp = 403,
                mensaje = "No tienes permisos para consultar este servicio de ubicaciones."
            )
        )
    )
}
