package com.example.pulzy.domain.usecase

import com.example.pulzy.domain.error.GeocodingError
import com.example.pulzy.domain.error.Resultado
import com.example.pulzy.domain.repository.GeocodingRepository
import com.example.pulzy.model.AccesoLocal
import com.example.pulzy.model.Establecimiento
import com.example.pulzy.model.Evento
import com.example.pulzy.model.RolLocal
import com.example.pulzy.model.SugerenciaDireccion
import com.example.pulzy.model.Tema
import com.example.pulzy.model.UbicacionEvento
import com.example.pulzy.model.Usuario
import java.math.BigDecimal
import java.util.Date
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeocodingUseCasesTest {

    private class FakeGeocodingRepository : GeocodingRepository {
        var llamadasSugerencias = 0
        var llamadasGeocoding = 0

        override suspend fun obtenerSugerencias(
            consulta: String,
            latitud: Double?,
            longitud: Double?,
            limite: Int
        ): Resultado<List<SugerenciaDireccion>> {
            llamadasSugerencias++
            return Resultado.Exito(
                listOf(
                    SugerenciaDireccion(
                        nombre = "Plaza Abaroa, La Paz",
                        categoria = "park",
                        latitud = -16.5082,
                        longitud = -68.1289
                    )
                )
            )
        }

        override suspend fun geocodificarDireccion(
            direccion: String,
            limite: Int
        ): Resultado<UbicacionEvento> {
            llamadasGeocoding++
            return Resultado.Exito(
                UbicacionEvento(
                    latitud = -16.5082,
                    longitud = -68.1289,
                    direccionLegible = "Plaza Abaroa, Sopocachi, La Paz"
                )
            )
        }
    }

    @Test
    fun buscarSugerencias_conMenosDeDosCaracteresNoLlamaAlRepositorio() = runTest {
        val fakeRepo = FakeGeocodingRepository()
        val useCase = BuscarSugerenciasUseCase(fakeRepo)

        val resultadoVacio = useCase(" ")
        val resultadoUno = useCase("a")

        assertTrue(resultadoVacio is Resultado.Error)
        assertTrue((resultadoVacio as Resultado.Error).error is GeocodingError.ConsultaMuyCorta)
        assertTrue(resultadoUno is Resultado.Error)
        assertTrue((resultadoUno as Resultado.Error).error is GeocodingError.ConsultaMuyCorta)
        assertEquals(0, fakeRepo.llamadasSugerencias)
    }

    @Test
    fun buscarSugerencias_conDosOMasCaracteresConsultaRepositorio() = runTest {
        val fakeRepo = FakeGeocodingRepository()
        val useCase = BuscarSugerenciasUseCase(fakeRepo)

        val resultado = useCase("  Pl  ")

        assertTrue(resultado is Resultado.Exito)
        assertEquals(1, fakeRepo.llamadasSugerencias)
        assertEquals("Plaza Abaroa, La Paz", (resultado as Resultado.Exito).datos.single().nombre)
    }

    @Test
    fun geocodificarDireccion_conMenosDeDosCaracteresNoLlamaAlRepositorio() = runTest {
        val fakeRepo = FakeGeocodingRepository()
        val useCase = GeocodificarDireccionUseCase(fakeRepo)

        val resultado = useCase("x")

        assertTrue(resultado is Resultado.Error)
        assertTrue((resultado as Resultado.Error).error is GeocodingError.ConsultaMuyCorta)
        assertEquals(0, fakeRepo.llamadasGeocoding)
    }

    @Test
    fun evento_heredaUbicacionDelEstablecimientoPorDefectoYPermiteSobrescribirla() {
        val usuario = Usuario(id = 1, nombre = "Admin")
        val ubicacionLocal = UbicacionEvento(
            latitud = -16.5082,
            longitud = -68.1289,
            direccionLegible = "Av. 20 de Octubre, Sopocachi"
        )
        val establecimiento = Establecimiento(
            id = 1,
            nombre = "Centro Cultural",
            direccion = "Av. 20 de Octubre, Sopocachi",
            cuentaDeCobro = "cta-01",
            responsable = AccesoLocal(1, usuario, RolLocal.ADMINISTRADOR),
            ubicacion = ubicacionLocal
        )

        val eventoHeredado = Evento(
            id = 1,
            titulo = "Charla Kotlin",
            fecha = Date(),
            cupo = 50,
            precioPorPersona = BigDecimal.ZERO,
            tema = Tema(1, "Tecnología"),
            establecimiento = establecimiento
        )
        assertEquals(ubicacionLocal, eventoHeredado.ubicacion)

        val ubicacionPersonalizada = UbicacionEvento(
            latitud = -16.5401,
            longitud = -68.0819,
            direccionLegible = "Campus Cota Cota, La Paz"
        )
        val eventoOtraSede = Evento(
            id = 2,
            titulo = "Hackathon",
            fecha = Date(),
            cupo = 80,
            precioPorPersona = BigDecimal.ZERO,
            tema = Tema(1, "Tecnología"),
            establecimiento = establecimiento,
            ubicacion = ubicacionPersonalizada
        )
        assertEquals(ubicacionPersonalizada, eventoOtraSede.ubicacion)
    }
}
