package com.example.pulzy.ui.mapa

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.example.pulzy.model.UbicacionEvento

/**
 * Resultado de intentar abrir las indicaciones "Cómo llegar".
 */
sealed interface ResultadoAperturaMapa {
    data object AbiertoEnGoogleMaps : ResultadoAperturaMapa
    data object AbiertoEnOtraAppMapas : ResultadoAperturaMapa
    data object AbiertoEnNavegadorWeb : ResultadoAperturaMapa
    data object SinAplicacionDisponible : ResultadoAperturaMapa
}

/**
 * Abstracción para abrir indicaciones externas hacia una [UbicacionEvento] (DIP).
 * Permite desacoplar las pantallas Compose de los Intents de Android y facilitar pruebas.
 */
interface NavegadorMapa {
    fun abrirComoLlegar(ubicacion: UbicacionEvento): ResultadoAperturaMapa
}

/**
 * Estrategia pura de resolución y respaldo (100% testeable en JVM sin framework Android):
 * 1. Intenta Google Maps (`geo:` con paquete `com.google.android.apps.maps`).
 * 2. Si no está instalado, intenta cualquier otra app de mapas (`geo:` sin paquete fijo).
 * 3. Si no hay apps de mapas, abre el enlace web equivalente en el navegador.
 */
class EstrategiaAperturaMapa(
    private val intentarAbrir: (uri: String, paquete: String?) -> Boolean
) : NavegadorMapa {

    override fun abrirComoLlegar(ubicacion: UbicacionEvento): ResultadoAperturaMapa {
        val uriGeo = MapsUriBuilder.construirUriGeo(
            latitud = ubicacion.latitud,
            longitud = ubicacion.longitud
        )

        if (intentarAbrir(uriGeo, MapsUriBuilder.GOOGLE_MAPS_PACKAGE)) {
            return ResultadoAperturaMapa.AbiertoEnGoogleMaps
        }

        if (intentarAbrir(uriGeo, null)) {
            return ResultadoAperturaMapa.AbiertoEnOtraAppMapas
        }

        val urlWeb = MapsUriBuilder.construirUrlWebComoLlegar(
            latitud = ubicacion.latitud,
            longitud = ubicacion.longitud
        )

        if (intentarAbrir(urlWeb, null)) {
            return ResultadoAperturaMapa.AbiertoEnNavegadorWeb
        }

        return ResultadoAperturaMapa.SinAplicacionDisponible
    }
}

/**
 * Implementación Android de [NavegadorMapa] usando únicamente `Intent(ACTION_VIEW)`.
 * Encapsula la construcción de Intents, resolución de paquetes y manejo de `ActivityNotFoundException`
 * fuera de los composables (Single Responsibility).
 */
class AndroidNavegadorMapa(
    private val context: Context
) : NavegadorMapa {

    private val estrategia = EstrategiaAperturaMapa { uri, paquete ->
        lanzarIntentView(uri = uri, paquete = paquete)
    }

    override fun abrirComoLlegar(ubicacion: UbicacionEvento): ResultadoAperturaMapa =
        estrategia.abrirComoLlegar(ubicacion)

    private fun lanzarIntentView(uri: String, paquete: String?): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, uri.toUri()).apply {
            if (paquete != null) {
                setPackage(paquete)
            }
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        if (intent.resolveActivity(context.packageManager) == null) {
            return false
        }

        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
