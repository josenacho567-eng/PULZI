package com.example.pulzy.ui.ubicacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pulzy.domain.error.GeocodingError
import com.example.pulzy.domain.error.Resultado
import com.example.pulzy.domain.usecase.BuscarSugerencias
import com.example.pulzy.domain.usecase.BuscarSugerenciasUseCase
import com.example.pulzy.domain.usecase.GeocodificarDireccion
import com.example.pulzy.model.SugerenciaDireccion
import com.example.pulzy.model.UbicacionEvento
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel encargado de gestionar la ubicación de un evento:
 * - Hereda por defecto la ubicación del establecimiento responsable.
 * - Permite activar "ubicación distinta", buscar sugerencias con debounce (400 ms) y cancelación.
 * - Permite geocodificar una dirección escrita manualmente cuando no haya sugerencias.
 * - Exige confirmación explícita antes de fijar la nueva ubicación.
 *
 * Depende únicamente de las abstracciones [BuscarSugerencias] y [GeocodificarDireccion].
 */
class UbicacionEventoViewModel(
    private val buscarSugerencias: BuscarSugerencias,
    private val geocodificarDireccion: GeocodificarDireccion,
    ubicacionEstablecimientoInicial: UbicacionEvento? = null,
    private val debounceMs: Long = DEBOUNCE_MS
) : ViewModel() {

    private data class PeticionBusqueda(
        val consulta: String = "",
        val intento: Int = 0,
        val activa: Boolean = false,
        val inmediata: Boolean = false
    )

    private sealed interface EventoBusquedaInterno {
        val consulta: String

        data class Cargando(override val consulta: String) : EventoBusquedaInterno
        data class Completado(
            override val consulta: String,
            val resultado: Resultado<List<SugerenciaDireccion>>
        ) : EventoBusquedaInterno
    }

    private enum class OperacionUbicacion {
        AUTOSUGERENCIAS,
        GEOCODIFICACION
    }

    private val _uiState = MutableStateFlow(
        UbicacionEventoUiState(ubicacionEstablecimiento = ubicacionEstablecimientoInicial)
    )
    val uiState: StateFlow<UbicacionEventoUiState> = _uiState.asStateFlow()

    private val _eventos = Channel<EventoUbicacionUi>(Channel.BUFFERED)
    val eventos: Flow<EventoUbicacionUi> = _eventos.receiveAsFlow()

    private val _peticionBusqueda = MutableStateFlow(PeticionBusqueda())
    private var geocodingJob: Job? = null
    private var ultimaOperacion: OperacionUbicacion = OperacionUbicacion.AUTOSUGERENCIAS
    private var contadorReintentos: Int = 0

    init {
        iniciarObservacionBusqueda()
    }

    /**
     * Configura o actualiza la ubicación heredada del establecimiento responsable.
     * Si el organizador no activó una ubicación distinta, el evento adopta esta ubicación por defecto.
     */
    fun onEstablecimientoActualizado(ubicacionEstablecimiento: UbicacionEvento?) {
        _uiState.update { actual ->
            if (actual.usarUbicacionDistinta) {
                actual.copy(ubicacionEstablecimiento = ubicacionEstablecimiento)
            } else {
                actual.copy(
                    ubicacionEstablecimiento = ubicacionEstablecimiento,
                    ubicacionConfirmada = ubicacionEstablecimiento,
                    estado = estadoPorDefecto(ubicacionEstablecimiento)
                )
            }
        }
    }

    /**
     * Activa o desactiva el modo "ubicación distinta a la del establecimiento".
     */
    fun onUsarUbicacionDistintaCambiado(usarDistinta: Boolean) {
        if (!usarDistinta) {
            onCancelar()
            return
        }
        cancelarBusquedasEnCurso()
        _uiState.update { actual ->
            actual.copy(
                usarUbicacionDistinta = true,
                textoBusqueda = "",
                estado = EstadoUbicacion.Inactivo
            )
        }
    }

    /**
     * Acción: texto cambiado en el buscador de direcciones.
     * Aplica validación de mínimo 2 caracteres y delega al flujo reactivo con debounce (400 ms).
     */
    fun onTextoCambiado(nuevoTexto: String) {
        geocodingJob?.cancel()
        val consultaLimpia = nuevoTexto.trim()

        if (consultaLimpia.length < MINIMO_CARACTERES) {
            cancelarBusquedasEnCurso()
            _uiState.update { actual ->
                actual.copy(
                    usarUbicacionDistinta = true,
                    textoBusqueda = nuevoTexto,
                    estado = EstadoUbicacion.Inactivo
                )
            }
            return
        }

        ultimaOperacion = OperacionUbicacion.AUTOSUGERENCIAS
        _uiState.update { actual ->
            val siguienteEstado = when (actual.estado) {
                is EstadoUbicacion.ConSugerencias,
                is EstadoUbicacion.Cargando -> actual.estado
                else -> EstadoUbicacion.Inactivo
            }
            actual.copy(
                usarUbicacionDistinta = true,
                textoBusqueda = nuevoTexto,
                estado = siguienteEstado
            )
        }
        _peticionBusqueda.value = PeticionBusqueda(
            consulta = consultaLimpia,
            intento = 0,
            activa = true,
            inmediata = false
        )
    }

    /**
     * Acción: el organizador elige una sugerencia de la lista; queda pendiente de confirmación.
     */
    fun onSugerenciaElegida(sugerencia: SugerenciaDireccion) {
        cancelarBusquedasEnCurso()
        val candidata = sugerencia.aUbicacionEvento()
        _uiState.update { actual ->
            actual.copy(
                usarUbicacionDistinta = true,
                textoBusqueda = sugerencia.nombre,
                estado = EstadoUbicacion.PendienteConfirmacion(candidata)
            )
        }
    }

    /**
     * Acción: geocodifica la dirección escrita manualmente (útil cuando no hay sugerencias).
     */
    fun onGeocodificarDireccionEscrita() {
        val consultaLimpia = _uiState.value.textoBusqueda.trim()
        cancelarBusquedasEnCurso()
        ultimaOperacion = OperacionUbicacion.GEOCODIFICACION

        if (consultaLimpia.length < MINIMO_CARACTERES) {
            val error = GeocodingError.ConsultaMuyCorta(MINIMO_CARACTERES)
            _uiState.update { it.copy(estado = EstadoUbicacion.Inactivo) }
            emitirErrorUnico(error.mensajeUsuario)
            return
        }

        geocodingJob = viewModelScope.launch {
            _uiState.update { it.copy(usarUbicacionDistinta = true, estado = EstadoUbicacion.Cargando) }
            when (val resultado = geocodificarDireccion(consultaLimpia)) {
                is Resultado.Exito -> {
                    _uiState.update {
                        it.copy(estado = EstadoUbicacion.PendienteConfirmacion(resultado.datos))
                    }
                }
                is Resultado.Error -> {
                    aplicarError(error = resultado.error, consulta = consultaLimpia)
                }
            }
        }
    }

    /**
     * Acción: confirma la ubicación seleccionada/geocodificada para asociarla al evento.
     */
    fun onConfirmarUbicacion() {
        val pendiente = _uiState.value.estado as? EstadoUbicacion.PendienteConfirmacion ?: return
        val confirmada = pendiente.ubicacionCandidata
        _uiState.update { actual ->
            actual.copy(
                ubicacionConfirmada = confirmada,
                textoBusqueda = confirmada.direccionLegible,
                estado = EstadoUbicacion.Confirmada(confirmada)
            )
        }
    }

    /**
     * Acción: cancela la búsqueda o selección personalizada y restaura la ubicación heredada
     * del establecimiento por defecto.
     */
    fun onCancelar() {
        cancelarBusquedasEnCurso()
        _uiState.update { actual ->
            val heredada = actual.ubicacionEstablecimiento
            actual.copy(
                usarUbicacionDistinta = false,
                textoBusqueda = "",
                ubicacionConfirmada = heredada,
                estado = estadoPorDefecto(heredada)
            )
        }
    }

    /**
     * Acción: reintenta la última operación fallida (autosugerencias o geocodificación directa)
     * sin esperar nuevamente el debounce.
     */
    fun onReintentar() {
        val actual = _uiState.value
        if (!actual.usarUbicacionDistinta) return

        when (ultimaOperacion) {
            OperacionUbicacion.GEOCODIFICACION -> onGeocodificarDireccionEscrita()
            OperacionUbicacion.AUTOSUGERENCIAS -> {
                val consultaLimpia = actual.textoBusqueda.trim()
                if (consultaLimpia.length < MINIMO_CARACTERES) {
                    val error = GeocodingError.ConsultaMuyCorta(MINIMO_CARACTERES)
                    _uiState.update { it.copy(estado = EstadoUbicacion.Inactivo) }
                    emitirErrorUnico(error.mensajeUsuario)
                    return
                }
                contadorReintentos++
                _peticionBusqueda.value = PeticionBusqueda(
                    consulta = consultaLimpia,
                    intento = contadorReintentos,
                    activa = true,
                    inmediata = true
                )
            }
        }
    }

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private fun iniciarObservacionBusqueda() {
        _peticionBusqueda
            .debounce { peticion ->
                if (!peticion.activa || peticion.inmediata) 0L else debounceMs
            }
            .distinctUntilChanged()
            .flatMapLatest { peticion ->
                if (!peticion.activa || peticion.consulta.length < MINIMO_CARACTERES) {
                    emptyFlow()
                } else {
                    flow {
                        emit(EventoBusquedaInterno.Cargando(peticion.consulta))
                        val base = _uiState.value.ubicacionEstablecimiento
                        val resultado = buscarSugerencias(
                            consulta = peticion.consulta,
                            latitud = base?.latitud,
                            longitud = base?.longitud
                        )
                        emit(EventoBusquedaInterno.Completado(peticion.consulta, resultado))
                    }
                }
            }
            .onEach { evento -> procesarEventoBusqueda(evento) }
            .launchIn(viewModelScope)
    }

    private fun procesarEventoBusqueda(evento: EventoBusquedaInterno) {
        val actual = _uiState.value
        // Descarta respuestas obsoletas si el texto cambió o se salió del modo personalizado.
        if (!actual.usarUbicacionDistinta || actual.textoBusqueda.trim() != evento.consulta) {
            return
        }

        when (evento) {
            is EventoBusquedaInterno.Cargando -> {
                _uiState.update { it.copy(estado = EstadoUbicacion.Cargando) }
            }
            is EventoBusquedaInterno.Completado -> {
                when (val resultado = evento.resultado) {
                    is Resultado.Exito -> {
                        val nuevoEstado = if (resultado.datos.isEmpty()) {
                            EstadoUbicacion.SinResultados(consulta = evento.consulta)
                        } else {
                            EstadoUbicacion.ConSugerencias(sugerencias = resultado.datos)
                        }
                        _uiState.update { it.copy(estado = nuevoEstado) }
                    }
                    is Resultado.Error -> {
                        aplicarError(error = resultado.error, consulta = evento.consulta)
                    }
                }
            }
        }
    }

    private fun aplicarError(error: GeocodingError, consulta: String) {
        val nuevoEstado = when (error) {
            is GeocodingError.SinResultados -> EstadoUbicacion.SinResultados(consulta = consulta)
            is GeocodingError.LimiteExcedido -> EstadoUbicacion.LimiteExcedido(error.mensajeUsuario)
            is GeocodingError.NoAutorizado -> EstadoUbicacion.ClaveInvalidaONoPermitida(
                codigoHttp = 401,
                mensaje = error.mensajeUsuario
            )
            is GeocodingError.AccesoDenegado -> EstadoUbicacion.ClaveInvalidaONoPermitida(
                codigoHttp = 403,
                mensaje = error.mensajeUsuario
            )
            is GeocodingError.ConsultaMuyCorta -> EstadoUbicacion.Inactivo
            is GeocodingError.SinConexion,
            is GeocodingError.TiempoAgotado,
            is GeocodingError.ErrorServidor,
            is GeocodingError.SolicitudInvalida,
            is GeocodingError.Desconocido -> EstadoUbicacion.ErrorRed(error.mensajeUsuario)
        }
        _uiState.update { it.copy(estado = nuevoEstado) }
        emitirErrorUnico(error.mensajeUsuario)
    }

    private fun emitirErrorUnico(mensaje: String) {
        _eventos.trySend(EventoUbicacionUi.MostrarError(mensaje))
    }

    private fun cancelarBusquedasEnCurso() {
        geocodingJob?.cancel()
        geocodingJob = null
        _peticionBusqueda.value = PeticionBusqueda(activa = false)
    }

    private fun estadoPorDefecto(ubicacion: UbicacionEvento?): EstadoUbicacion =
        if (ubicacion != null) EstadoUbicacion.Confirmada(ubicacion) else EstadoUbicacion.Inactivo

    override fun onCleared() {
        _eventos.close()
    }

    companion object {
        const val DEBOUNCE_MS = 400L
        const val MINIMO_CARACTERES = BuscarSugerenciasUseCase.MINIMO_CARACTERES
    }
}
