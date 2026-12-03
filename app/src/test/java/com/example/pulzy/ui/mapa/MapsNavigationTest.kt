package com.example.pulzy.ui.mapa

import com.example.pulzy.model.UbicacionEvento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MapsNavigationTest {

    private val ubicacionPrueba = UbicacionEvento(
        latitud = -16.5082,
        longitud = -68.1289,
        direccionLegible = "Av. 20 de Octubre 2164, Sopocachi, La Paz"
    )

    @Test
    fun construirUriGeo_usaSoloLatitudYLongitudConPuntoDecimal() {
        val uri = MapsUriBuilder.construirUriGeo(-16.5082, -68.1289)
        assertEquals("geo:-16.5082,-68.1289?q=-16.5082,-68.1289", uri)
    }

    @Test
    fun construirUrlWebComoLlegar_usaSoloLatitudYLongitudSinApiKey() {
        val url = MapsUriBuilder.construirUrlWebComoLlegar(-16.5082, -68.1289)
        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=-16.5082,-68.1289",
            url
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun construirUriGeo_rechazaLatitudFueraDeRango() {
        MapsUriBuilder.construirUriGeo(95.0, -68.1289)
    }

    @Test
    fun abrirComoLlegar_priorizaGoogleMapsCuandoEstaInstalado() {
        val intentos = mutableListOf<Pair<String, String?>>()
        val estrategia = EstrategiaAperturaMapa { uri, paquete ->
            intentos.add(uri to paquete)
            paquete == MapsUriBuilder.GOOGLE_MAPS_PACKAGE
        }

        val resultado = estrategia.abrirComoLlegar(ubicacionPrueba)

        assertEquals(ResultadoAperturaMapa.AbiertoEnGoogleMaps, resultado)
        assertEquals(1, intentos.size)
        assertEquals("geo:-16.5082,-68.1289?q=-16.5082,-68.1289", intentos[0].first)
        assertEquals(MapsUriBuilder.GOOGLE_MAPS_PACKAGE, intentos[0].second)
    }

    @Test
    fun abrirComoLlegar_usaOtraAppDeMapasSiGoogleMapsNoEstaInstalado() {
        val intentos = mutableListOf<Pair<String, String?>>()
        val estrategia = EstrategiaAperturaMapa { uri, paquete ->
            intentos.add(uri to paquete)
            uri.startsWith("geo:") && paquete == null
        }

        val resultado = estrategia.abrirComoLlegar(ubicacionPrueba)

        assertEquals(ResultadoAperturaMapa.AbiertoEnOtraAppMapas, resultado)
        assertEquals(2, intentos.size)
        assertEquals(MapsUriBuilder.GOOGLE_MAPS_PACKAGE, intentos[0].second)
        assertEquals(null, intentos[1].second)
        assertTrue(intentos[1].first.startsWith("geo:"))
    }

    @Test
    fun abrirComoLlegar_usaNavegadorWebSiNoHayAppsDeMapasInstaladas() {
        val intentos = mutableListOf<Pair<String, String?>>()
        val estrategia = EstrategiaAperturaMapa { uri, paquete ->
            intentos.add(uri to paquete)
            uri.startsWith("https://www.google.com/maps/dir/")
        }

        val resultado = estrategia.abrirComoLlegar(ubicacionPrueba)

        assertEquals(ResultadoAperturaMapa.AbiertoEnNavegadorWeb, resultado)
        assertEquals(3, intentos.size)
        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=-16.5082,-68.1289",
            intentos[2].first
        )
        assertEquals(null, intentos[2].second)
    }

    @Test
    fun abrirComoLlegar_devuelveSinAplicacionDisponibleSiNoHayMapasNiNavegador() {
        val estrategia = EstrategiaAperturaMapa { _, _ -> false }

        val resultado = estrategia.abrirComoLlegar(ubicacionPrueba)

        assertEquals(ResultadoAperturaMapa.SinAplicacionDisponible, resultado)
    }
}
