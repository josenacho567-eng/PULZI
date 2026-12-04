package com.example.pulzy.ui.ubicacion

import com.example.pulzy.model.SugerenciaDireccion
import com.example.pulzy.model.UbicacionEvento

/**
 * Máquina de estados mutuamente excluyentes para el flujo de selección y confirmación
 * de ubicación de un evento.
 */
sealed interface EstadoUbicacion {
    /** Sin búsqueda en curso (menos de 2 caracteres o esperando entrada del organizador). */
    data object Inactivo : EstadoUbicacion

    /** Consulta de autosugerencias o geocodificación en curso. */
    data object Cargando : EstadoUbicacion

    /** Lista de sugerencias disponible para que el organizador elija una. */
    data class ConSugerencias(
        val sugerencias: List<SugerenciaDireccion>
    ) : EstadoUbicacion

    /** La búsqueda o geocodificación terminó sin coincidencias. */
    data class SinResultados(
        val consulta: String
    ) : EstadoUbicacion

    /** Ubicación elegida o geocodificada, esperando confirmación explícita del organizador. */
    data class PendienteConfirmacion(
        val ubicacionCandidata: UbicacionEvento
    ) : EstadoUbicacion

    /** Error de conectividad, timeout o fallo del servidor remoto. */
    data class ErrorRed(
        val mensaje: String
    ) : EstadoUbicacion

    /** HTTP 429: se excedió la cuota diaria o el límite de tasa del servicio. */
    data class LimiteExcedido(
        val mensaje: String
    ) : EstadoUbicacion

    /** HTTP 401 o 403: clave de API inválida, ausente o sin permiso para el endpoint. */
    data class ClaveInvalidaONoPermitida(
        val codigoHttp: Int,
        val mensaje: String
    ) : EstadoUbicacion

    /** Ubicación final confirmada (heredada del establecimiento o personalizada). */
    data class Confirmada(
        val ubicacion: UbicacionEvento
    ) : EstadoUbicacion
}

/**
 * Estado único e inmutable expuesto por [UbicacionEventoViewModel] mediante `StateFlow`.
 * Combina datos persistentes del formulario con la máquina de estados [EstadoUbicacion].
 */
data class UbicacionEventoUiState(
    val ubicacionEstablecimiento: UbicacionEvento? = null,
    val usarUbicacionDistinta: Boolean = false,
    val textoBusqueda: String = "",
    val ubicacionConfirmada: UbicacionEvento? = ubicacionEstablecimiento,
    val estado: EstadoUbicacion = if (ubicacionEstablecimiento != null) {
        EstadoUbicacion.Confirmada(ubicacionEstablecimiento)
    } else {
        EstadoUbicacion.Inactivo
    }
)

/**
 * Eventos efímeros de un solo uso (por ejemplo, mostrar un Snackbar de error).
 * Se emiten por un Channel para no repetirse al rotar la pantalla.
 */
sealed interface EventoUbicacionUi {
    data class MostrarError(val mensaje: String) : EventoUbicacionUi
}
