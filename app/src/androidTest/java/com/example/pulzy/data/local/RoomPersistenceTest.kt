package com.example.pulzy.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pulzy.data.local.entities.CredencialEntity
import com.example.pulzy.data.local.entities.EstablecimientoEntity
import com.example.pulzy.data.local.entities.EventoEntity
import com.example.pulzy.data.local.entities.EventoGuardadoEntity
import com.example.pulzy.data.local.entities.UsuarioEntity
import com.example.pulzy.data.repository.RoomBookingRepository
import com.example.pulzy.data.repository.RoomPaymentRepository
import com.example.pulzy.data.repository.RoomSocialRepository
import com.example.pulzy.model.ConnectionStatus
import com.example.pulzy.model.PaymentStatus
import com.example.pulzy.model.ReservationStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomPersistenceTest {

    private lateinit var context: Context
    private val dbName = "pulzi_persistence_test.db"

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(dbName)
    }

    @After
    fun cleanup() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun testDataPersistsAfterReopeningDatabase() = runBlocking {
        val db1 = Room.databaseBuilder(context, PulziDatabase::class.java, dbName).build()

        val user = UsuarioEntity(correo = "persistencia@pulzi.app", nombre = "Laura", universidad = "UPB")
        val friend = UsuarioEntity(correo = "amigo@pulzi.app", nombre = "Diego", universidad = "UPB")
        db1.userDao().insertUsuario(user)
        db1.userDao().insertUsuario(friend)

        val cred = CredencialEntity(
            usuarioId = user.id,
            hash = byteArrayOf(10, 20, 30),
            sal = byteArrayOf(40, 50, 60)
        )
        db1.userDao().insertCredencial(cred)

        val venue = EstablecimientoEntity(
            nombre = "Club de Jazz",
            ubicacion = "Sopocachi",
            creadorId = user.id
        )
        db1.venueDao().insertEstablecimiento(venue)

        val event = EventoEntity(
            titulo = "Concierto Nocturno",
            organizador = "Club de Jazz",
            fechaMillis = System.currentTimeMillis() + 86_400_000L,
            lugar = "Sopocachi",
            creadorId = user.id,
            establecimientoId = venue.id,
            cupo = 20,
            precioCentavos = 1500
        )
        db1.eventDao().insertEvento(event)

        db1.userDao().insertEventoGuardado(EventoGuardadoEntity(usuarioId = user.id, eventoId = event.id))

        // Reservas, pagos y comprobantes mediante los repositorios Room
        val bookings1 = RoomBookingRepository(db1)
        val payments1 = RoomPaymentRepository(db1)
        val social1 = RoomSocialRepository(db1)

        val plan = bookings1.createPlan(user.id, event.id, "Salida Jazz")
        bookings1.addParticipant(user.id, plan.id, friend.id)
        bookings1.respond(friend.id, plan.id, true)
        val reserva = bookings1.reserve(user.id, plan.id) // 2 personas * 1500 = 3000

        val pago = payments1.register(user.id, reserva.id, "REF-PERSIST-1", 3000)
        val comprobante = payments1.confirm(user.id, pago.id)

        // Social: grupo, invitación aceptada, conexión, mensaje, momento y comentario
        val grupo = social1.createGroup(user.id, "Crew Jazz")
        val invitacion = social1.invite(user.id, grupo.id, friend.id)
        social1.respondInvite(friend.id, invitacion.id, true)

        val conexion = social1.requestConnection(user.id, friend.id)
        social1.acceptConnection(friend.id, conexion.id)
        social1.sendMessage(user.id, conexion.id, "Nos vemos a las 8")

        val momento = social1.postMoment(user.id, "Noche increíble")
        social1.comment(friend.id, momento.id, "Totalmente!")

        // Simula el cierre completo de la app cerrando la instancia de Room
        db1.close()

        // Reabre la base de datos desde disco con instancias nuevas de repositorios
        val db2 = Room.databaseBuilder(context, PulziDatabase::class.java, dbName).build()
        val bookings2 = RoomBookingRepository(db2)
        val payments2 = RoomPaymentRepository(db2)
        val social2 = RoomSocialRepository(db2)

        val fetchedUser = db2.userDao().getUsuarioById(user.id)
        assertNotNull(fetchedUser)
        assertEquals("Laura", fetchedUser?.nombre)
        assertEquals("persistencia@pulzi.app", fetchedUser?.correo)

        val fetchedCred = db2.userDao().getCredencialByUsuarioId(user.id)
        assertNotNull(fetchedCred)

        val fetchedVenue = db2.venueDao().getEstablecimientoById(venue.id)
        assertNotNull(fetchedVenue)
        assertEquals("Club de Jazz", fetchedVenue?.nombre)

        val fetchedEvent = db2.eventDao().getEventoById(event.id)
        assertNotNull(fetchedEvent)
        assertEquals("Concierto Nocturno", fetchedEvent?.titulo)

        val guardados = db2.userDao().getEventosGuardadosIds(user.id)
        assertEquals(1, guardados.size)
        assertEquals(event.id, guardados[0])

        // Verifica persistencia de planes y reservas
        val persistedPlans = bookings2.observarPlanesDelUsuario(user.id).first()
        assertEquals(1, persistedPlans.size)
        assertEquals("Salida Jazz", persistedPlans.single().title)
        assertEquals(2, persistedPlans.single().participants.size)

        val persistedReservas = bookings2.observarReservasDelUsuario(user.id).first()
        assertEquals(1, persistedReservas.size)
        assertEquals(ReservationStatus.CONFIRMED, persistedReservas.single().status)
        assertEquals(3000, persistedReservas.single().paidCents)

        // Verifica persistencia de pagos y comprobantes
        val persistedPagos = payments2.observarPagosDelUsuario(user.id).first()
        assertEquals(1, persistedPagos.size)
        assertEquals(PaymentStatus.CONFIRMED, persistedPagos.single().status)

        val persistedComprobantes = payments2.observarComprobantesDelUsuario(user.id).first()
        assertEquals(1, persistedComprobantes.size)
        assertEquals(comprobante.id, persistedComprobantes.single().id)

        // Verifica persistencia social
        val persistedGrupos = social2.observarGruposDelUsuario(friend.id).first()
        assertEquals(1, persistedGrupos.size)
        assertEquals(setOf(user.id, friend.id), persistedGrupos.single().memberIds)

        val persistedConexiones = social2.observarConexionesDelUsuario(user.id).first()
        assertEquals(1, persistedConexiones.size)
        assertEquals(ConnectionStatus.ACCEPTED, persistedConexiones.single().status)

        val persistedMensajes = social2.observarConversacion(friend.id, conexion.id).first()
        assertEquals(1, persistedMensajes.size)
        assertEquals("Nos vemos a las 8", persistedMensajes.single().text)

        val persistedMomentos = social2.observarMomentos().first()
        assertEquals(1, persistedMomentos.size)
        assertEquals("Noche increíble", persistedMomentos.single().text)

        val persistedComentarios = social2.observarComentarios().first()
        assertEquals(1, persistedComentarios.size)
        assertEquals("Totalmente!", persistedComentarios.single().text)

        db2.close()
    }
}
