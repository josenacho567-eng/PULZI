package com.example.pulzy.data.repository

import com.example.pulzy.data.remote.GeocodingErrorMapper
import com.example.pulzy.data.remote.LatLngApiService
import com.example.pulzy.data.remote.aSugerenciaDireccion
import com.example.pulzy.data.remote.aUbicacionEvento
import com.example.pulzy.domain.error.GeocodingError
import com.example.pulzy.domain.error.Resultado
import com.example.pulzy.domain.repository.GeocodingRepository
import com.example.pulzy.model.SugerenciaDireccion
import com.example.pulzy.model.UbicacionEvento
import kotlin.coroutines.cancellation.CancellationException

/**
 * Implementación de [GeocodingRepository] respaldada por la API de LatLng mediante Retrofit.
 * Es la única clase que invoca [LatLngApiService], traduce DTOs a modelos de dominio
 * y convierte cualquier error en [Resultado.Error] sin propagar excepciones hacia arriba.
 */
class LatLngGeocodingRepository(
    private val api: LatLngApiService,
    private val autosuggestUrl: String = LatLngApiService.AUTOSUGGEST_URL
) : GeocodingRepository {

    override suspend fun obtenerSugerencias(
        consulta: String,
        latitud: Double?,
        longitud: Double?,
        limite: Int
    ): Resultado<List<SugerenciaDireccion>> = try {
        val respuesta = api.autosugerir(
            url = autosuggestUrl,
            consulta = consulta.trim(),
            latitud = latitud,
            longitud = longitud,
            limite = limite,
            pais = LatLngApiService.DEFAULT_COUNTRY
        )
        val sugerencias = respuesta.results.mapNotNull { it.aSugerenciaDireccion() }
        Resultado.Exito(sugerencias)
    } catch (e: CancellationException) {
        // Cancelar una corrutina no es un error de negocio: debe propagarse.
        throw e
    } catch (e: Exception) {
        Resultado.Error(GeocodingErrorMapper.mapException(e))
    }

    override suspend fun geocodificarDireccion(
        direccion: String,
        limite: Int
    ): Resultado<UbicacionEvento> = try {
        val consultaLimpia = direccion.trim()
        val respuesta = api.geocodificar(
            consulta = consultaLimpia,
            limite = limite,
            idioma = LatLngApiService.DEFAULT_LANG
        )
        val ubicacion = respuesta.features
            .firstNotNullOfOrNull { it.aUbicacionEvento(direccionRespaldo = consultaLimpia) }

        if (ubicacion != null) {
            Resultado.Exito(ubicacion)
        } else {
            Resultado.Error(GeocodingError.SinResultados())
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Resultado.Error(GeocodingErrorMapper.mapException(e))
    }
}
