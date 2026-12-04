package com.example.pulzy.data.remote

import com.example.pulzy.domain.error.GeocodingError
import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * Traduce códigos HTTP y excepciones de red/serialización a errores tipados de dominio [GeocodingError].
 * Aísla a la capa de dominio de dependencias de Retrofit/OkHttp.
 */
object GeocodingErrorMapper {

    fun mapHttpCode(codigoHttp: Int): GeocodingError = when (codigoHttp) {
        400 -> GeocodingError.SolicitudInvalida()
        401 -> GeocodingError.NoAutorizado()
        403 -> GeocodingError.AccesoDenegado()
        429 -> GeocodingError.LimiteExcedido()
        in 500..599 -> GeocodingError.ErrorServidor(codigoHttp = codigoHttp)
        else -> GeocodingError.Desconocido(detalle = "Código HTTP $codigoHttp")
    }

    fun mapException(throwable: Throwable): GeocodingError = when (throwable) {
        is HttpException -> mapHttpCode(throwable.code())
        is SocketTimeoutException -> GeocodingError.TiempoAgotado()
        is IOException -> GeocodingError.SinConexion()
        is SerializationException -> GeocodingError.Desconocido(detalle = throwable.message)
        else -> GeocodingError.Desconocido(detalle = throwable.message)
    }
}
