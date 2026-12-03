package com.example.pulzy.domain.error

/**
 * Errores tipados del módulo de geocodificación y autosugerencias.
 * Vive en la capa de dominio para que ViewModels y Casos de Uso no dependan de Retrofit ni OkHttp.
 */
sealed class GeocodingError(open val mensajeUsuario: String) {

    /** HTTP 400: parámetros inválidos o mal formados. */
    data class SolicitudInvalida(
        override val mensajeUsuario: String = "La dirección ingresada no es válida."
    ) : GeocodingError(mensajeUsuario)

    /** HTTP 401: clave de API ausente o inválida. */
    data class NoAutorizado(
        override val mensajeUsuario: String = "No se pudo autenticar con el servicio de ubicaciones."
    ) : GeocodingError(mensajeUsuario)

    /** HTTP 403: clave sin permisos para el endpoint solicitado (ej. Server Key en autosuggest). */
    data class AccesoDenegado(
        override val mensajeUsuario: String = "No tienes permisos para consultar este servicio de ubicaciones."
    ) : GeocodingError(mensajeUsuario)

    /** HTTP 429: cuota diaria (3.000 llamadas/día) o límite de tasa excedido. */
    data class LimiteExcedido(
        override val mensajeUsuario: String = "Se alcanzó el límite de búsquedas por hoy. Intenta más tarde."
    ) : GeocodingError(mensajeUsuario)

    /** HTTP 500–599: fallo interno del servidor remoto. */
    data class ErrorServidor(
        val codigoHttp: Int = 500,
        override val mensajeUsuario: String = "El servicio de ubicaciones no está disponible temporalmente."
    ) : GeocodingError(mensajeUsuario)

    /** Timeout de conexión, lectura o escritura. */
    data class TiempoAgotado(
        override val mensajeUsuario: String = "La búsqueda tardó demasiado. Verifica tu conexión e inténtalo de nuevo."
    ) : GeocodingError(mensajeUsuario)

    /** Fallo de red / sin conexión a internet. */
    data class SinConexion(
        override val mensajeUsuario: String = "Sin conexión a internet. Revisa tu red e inténtalo de nuevo."
    ) : GeocodingError(mensajeUsuario)

    /** El geocoding respondió correctamente, pero sin resultados válidos. */
    data class SinResultados(
        override val mensajeUsuario: String = "No se encontraron ubicaciones para esa dirección."
    ) : GeocodingError(mensajeUsuario)

    /** Validación de negocio antes de consultar la red (mínimo 2 caracteres). */
    data class ConsultaMuyCorta(
        val minimoCaracteres: Int = 2,
        override val mensajeUsuario: String = "Escribe al menos $minimoCaracteres caracteres para buscar."
    ) : GeocodingError(mensajeUsuario)

    /** Cualquier otro error inesperado (ej. JSON mal formado o código HTTP no contemplado). */
    data class Desconocido(
        val detalle: String? = null,
        override val mensajeUsuario: String = "Ocurrió un error inesperado al consultar la ubicación."
    ) : GeocodingError(mensajeUsuario)
}

/**
 * Envoltorio de resultado de operaciones de dominio/repositorio, evitando lanzar excepciones hacia la UI.
 */
sealed class Resultado<out T> {
    data class Exito<out T>(val datos: T) : Resultado<T>()
    data class Error(val error: GeocodingError) : Resultado<Nothing>()
}
