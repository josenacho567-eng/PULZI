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
        db1.userDao().insertUsuario(user)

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
            fechaMillis = System.currentTimeMillis() + 100000,
            lugar = "Sopocachi",
            creadorId = user.id,
            establecimientoId = venue.id
        )
        db1.eventDao().insertEvento(event)

        db1.userDao().insertEventoGuardado(EventoGuardadoEntity(usuarioId = user.id, eventoId = event.id))

        db1.close()

        val db2 = Room.databaseBuilder(context, PulziDatabase::class.java, dbName).build()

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

        db2.close()
    }
}
