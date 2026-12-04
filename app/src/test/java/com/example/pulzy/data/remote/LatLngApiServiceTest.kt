package com.example.pulzy.data.remote

import com.example.pulzy.data.repository.LatLngGeocodingRepository
import com.example.pulzy.domain.error.GeocodingError
import com.example.pulzy.domain.error.Resultado
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class LatLngApiServiceTest {

    private lateinit var server: MockWebServer
    private lateinit var client: OkHttpClient
    private lateinit var api: LatLngApiService
    private lateinit var repository: LatLngGeocodingRepository

    @Before
    fun preparar() {
        server = MockWebServer().apply { start() }
        client = OkHttpClient.Builder()
            .connectTimeout(1, TimeUnit.SECONDS)
            .readTimeout(1, TimeUnit.SECONDS)
            .writeTimeout(1, TimeUnit.SECONDS)
            .addInterceptor(LatLngAuthInterceptor(serverKey = "clave-prueba-local"))
            .build()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(client)
            .addConverterFactory(
                RetrofitClient.json.asConverterFactory("application/json; charset=UTF-8".toMediaType())
            )
            .build()
            .create(LatLngApiService::class.java)
        repository = LatLngGeocodingRepository(
            api = api,
            autosuggestUrl = server.url("/autosuggest").toString()
        )
    }

    @After
    fun cerrar() {
        client.dispatcher.executorService.shutdownNow()
        client.connectionPool.evictAll()
        runCatching { server.shutdown() }
    }

    @Test
    fun retrofitClient_exponeUnaUnicaInstanciaDeRetrofit() {
        assertSame(RetrofitClient.retrofit, RetrofitClient.retrofit)
        assertSame(RetrofitClient.api, RetrofitClient.api)
    }

    @Test
    fun geocodificar_enviaCabeceraYConvierteOrdenGeoJsonLongitudLatitud() = runBlocking {
        server.enqueue(
            MockResponse()
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "type": "FeatureCollection",
                      "clave_desconocida": 123,
                      "features": [
                        {
                          "type": "Feature",
                          "geometry": { "type": "Point", "coordinates": [-122.3321, 47.6062] },
                          "properties": {
                            "name": "Seattle",
                            "state": "Washington",
                            "country": "United States",
                            "type": "city",
                            "campo_extra": true
                          }
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )

        val resultado = repository.geocodificarDireccion("Seattle")

        assertTrue("Esperaba Exito pero fue: $resultado", resultado is Resultado.Exito)
        val peticion = server.takeRequest(1, TimeUnit.SECONDS)!!
        assertEquals("GET", peticion.method)
        assertEquals("clave-prueba-local", peticion.getHeader(LatLngAuthInterceptor.HEADER_API_KEY))
        assertEquals("Seattle", peticion.requestUrl?.queryParameter("q"))
        assertEquals("es", peticion.requestUrl?.queryParameter("lang"))

        val ubicacion = (resultado as Resultado.Exito).datos
        assertEquals(47.6062, ubicacion.latitud, 0.0001)
        assertEquals(-122.3321, ubicacion.longitud, 0.0001)
        assertEquals("Seattle, Washington, United States", ubicacion.direccionLegible)
    }

    @Test
    fun geocodificar_listaVaciaDevuelveSinResultados() = runBlocking {
        server.enqueue(
            MockResponse()
                .addHeader("Content-Type", "application/json")
                .setBody("""{"type":"FeatureCollection","features":[]}""")
        )

        val resultado = repository.geocodificarDireccion("direccion inexistente")

        assertTrue(resultado is Resultado.Error)
        assertTrue((resultado as Resultado.Error).error is GeocodingError.SinResultados)
    }

    @Test
    fun autosugerir_enviaParametrosCountryBoYConvierteSugerencias() = runBlocking {
        server.enqueue(
            MockResponse()
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "type": "autosuggest",
                      "query": "star",
                      "count": 2,
                      "extra": "ignorar",
                      "results": [
                        { "name": "Starbucks", "category": "cafe", "lat": 47.6101, "lon": -122.3420 },
                        { "name": "Star Nails", "lat": 47.6130, "lon": -122.3352 }
                      ]
                    }
                    """.trimIndent()
                )
        )

        val resultado = repository.obtenerSugerencias(consulta = "star", latitud = -16.5, longitud = -68.15)

        assertTrue("Esperaba Exito pero fue: $resultado", resultado is Resultado.Exito)
        val peticion = server.takeRequest(1, TimeUnit.SECONDS)!!
        assertEquals("clave-prueba-local", peticion.getHeader(LatLngAuthInterceptor.HEADER_API_KEY))
        assertEquals("star", peticion.requestUrl?.queryParameter("q"))
        assertEquals("bo", peticion.requestUrl?.queryParameter("country"))
        assertEquals("5", peticion.requestUrl?.queryParameter("limit"))
        assertEquals("-16.5", peticion.requestUrl?.queryParameter("lat"))
        assertEquals("-68.15", peticion.requestUrl?.queryParameter("lon"))

        val sugerencias = (resultado as Resultado.Exito).datos
        assertEquals(2, sugerencias.size)
        assertEquals("Starbucks", sugerencias[0].nombre)
        assertEquals("cafe", sugerencias[0].categoria)
        assertEquals(47.6101, sugerencias[0].latitud, 0.0001)
        assertEquals(-122.3420, sugerencias[0].longitud, 0.0001)
        assertEquals(null, sugerencias[1].categoria)
    }

    @Test
    fun erroresHttp_400_401_403_429_500_seMapeanCorrectamente() = runBlocking {
        val casos = listOf(
            400 to GeocodingError.SolicitudInvalida::class.java,
            401 to GeocodingError.NoAutorizado::class.java,
            403 to GeocodingError.AccesoDenegado::class.java,
            429 to GeocodingError.LimiteExcedido::class.java,
            500 to GeocodingError.ErrorServidor::class.java
        )

        casos.forEach { (codigo, claseEsperada) ->
            server.enqueue(MockResponse().setResponseCode(codigo).setBody("{}"))
            val resultado = repository.geocodificarDireccion("La Paz")
            assertTrue("Esperaba Error para HTTP $codigo", resultado is Resultado.Error)
            assertEquals(claseEsperada, (resultado as Resultado.Error).error::class.java)
        }
    }

    @Test
    fun mapperDeErrores_traduceTimeoutYRedSinBloquearSockets() {
        assertTrue(GeocodingErrorMapper.mapException(SocketTimeoutException("timeout")) is GeocodingError.TiempoAgotado)
        assertTrue(GeocodingErrorMapper.mapException(IOException("sin red")) is GeocodingError.SinConexion)
    }

    @Test
    fun falloDeConexion_devuelveSinConexion() = runBlocking {
        server.shutdown()

        val resultado = repository.obtenerSugerencias("Plaza")

        assertTrue(resultado is Resultado.Error)
        assertTrue((resultado as Resultado.Error).error is GeocodingError.SinConexion)
    }
}
