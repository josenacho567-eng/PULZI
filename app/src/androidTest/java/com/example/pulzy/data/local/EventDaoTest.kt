package com.example.pulzy.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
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
class EventDaoTest {

    private lateinit var db: PulziDatabase

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PulziDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun testEventWithoutCreator() = runBlocking {
        val event = EventoEntity(
            titulo = "Jazz al atardecer",
            organizador = "Comunidad PULZI",
            fechaMillis = System.currentTimeMillis(),
            lugar = "Sopocachi, La Paz",
            cupo = 50,
            precioCentavos = 0
        )
        db.eventDao().insertEvento(event)

        val fetched = db.eventDao().getEventoById(event.id)
        assertNotNull(fetched)
        assertEquals("Jazz al atardecer", fetched?.titulo)
        assertEquals(null, fetched?.creadorId)
    }

    @Test
    fun testEventBookmarks() = runBlocking {
        val user = UsuarioEntity(correo = "user@pulzi.app", nombre = "Carlos", universidad = "UPB")
        db.userDao().insertUsuario(user)

        val event = EventoEntity(
            titulo = "Noche de Rock",
            organizador = "Teatro 16",
            fechaMillis = System.currentTimeMillis(),
            lugar = "La Paz"
        )
        db.eventDao().insertEvento(event)

        db.userDao().insertEventoGuardado(EventoGuardadoEntity(usuarioId = user.id, eventoId = event.id))

        val guardados = db.userDao().getEventosGuardadosIds(user.id)
        assertEquals(1, guardados.size)
        assertEquals(event.id, guardados[0])
    }
}
