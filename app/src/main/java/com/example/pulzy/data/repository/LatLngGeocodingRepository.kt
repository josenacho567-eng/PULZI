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
 * Implementación de [GeocodingRepository] con las llamadas a la API separadas
 * del manejo de resultados del dominio para poder acoplar o desacoplar la fuente remota.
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
        val sugerencias = consultarSugerenciasEnApi(
            consulta = consulta.trim(),
            latitud = latitud,
            longitud = longitud,
            limite = limite
        )
        Resultado.Exito(sugerencias)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Resultado.Error(GeocodingErrorMapper.mapException(e))
    }

    override suspend fun geocodificarDireccion(
        direccion: String,
        limite: Int
    ): Resultado<UbicacionEvento> = try {
        val consultaLimpia = direccion.trim()
        val ubicacion = consultarGeocodificacionEnApi(
            consulta = consultaLimpia,
            limite = limite
        )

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

    // --- Funciones de API ---

    suspend fun consultarSugerenciasEnApi(
        consulta: String,
        latitud: Double?,
        longitud: Double?,
        limite: Int
    ): List<SugerenciaDireccion> {
        val respuesta = api.autosugerir(
            url = autosuggestUrl,
            consulta = consulta,
            latitud = latitud,
            longitud = longitud,
            limite = limite,
            pais = LatLngApiService.DEFAULT_COUNTRY
        )
        return respuesta.results.mapNotNull { it.aSugerenciaDireccion() }
    }

    suspend fun consultarGeocodificacionEnApi(
        consulta: String,
        limite: Int
    ): UbicacionEvento? {
        val respuesta = api.geocodificar(
            consulta = consulta,
            limite = limite,
            idioma = LatLngApiService.DEFAULT_LANG
        )
        return respuesta.features
            .firstNotNullOfOrNull { it.aUbicacionEvento(direccionRespaldo = consulta) }
    }
}
