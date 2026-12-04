package com.example.pulzy.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pulzy.data.local.entities.ConexionEntity
import com.example.pulzy.data.local.entities.GrupoEntity
import com.example.pulzy.data.local.entities.UsuarioEntity
import com.example.pulzy.model.ConnectionStatus
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SocialDaoTest {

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
    fun testSocialGroupAndConnection() = runBlocking {
        val u1 = UsuarioEntity(correo = "u1@pulzi.app", nombre = "Mario", universidad = "UPB")
        val u2 = UsuarioEntity(correo = "u2@pulzi.app", nombre = "Sofia", universidad = "UMSA")
        db.userDao().insertUsuario(u1)
        db.userDao().insertUsuario(u2)

        val grupo = GrupoEntity(nombre = "Crew Innovación", creadorId = u1.id)
        db.socialDao().insertGrupo(grupo)

        val fetchedGrupo = db.socialDao().getGrupoById(grupo.id)
        assertNotNull(fetchedGrupo)
        assertEquals("Crew Innovación", fetchedGrupo?.nombre)

        val conexion = ConexionEntity(solicitanteId = u1.id, destinatarioId = u2.id, estado = ConnectionStatus.ACCEPTED)
        db.socialDao().insertConexion(conexion)

        val fetchedConexion = db.socialDao().getConexionEntre(u1.id, u2.id)
        assertNotNull(fetchedConexion)
        assertEquals(ConnectionStatus.ACCEPTED, fetchedConexion?.estado)
    }
}
