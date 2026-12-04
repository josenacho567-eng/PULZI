package com.example.pulzy.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pulzy.data.local.entities.CredencialEntity
import com.example.pulzy.data.local.entities.TemaEntity
import com.example.pulzy.data.local.entities.UsuarioEntity
import com.example.pulzy.data.local.entities.VerificacionEntity
import com.example.pulzy.model.VerificationStatus
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserDaoTest {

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
    fun testInsertAndGetUsuario() = runBlocking {
        val user = UsuarioEntity(correo = "test@pulzi.app", nombre = "María", universidad = "UPB")
        db.userDao().insertUsuario(user)

        val fetched = db.userDao().getUsuarioByCorreo("test@pulzi.app")
        assertNotNull(fetched)
        assertEquals("María", fetched?.nombre)
    }

    @Test(expected = android.database.sqlite.SQLiteConstraintException::class)
    fun testUniqueCorreoConstraint() = runBlocking {
        val user1 = UsuarioEntity(correo = "DUPLICADO@pulzi.app", nombre = "User 1", universidad = "UPB")
        val user2 = UsuarioEntity(correo = "duplicado@pulzi.app", nombre = "User 2", universidad = "UMSA")

        db.userDao().insertUsuario(user1)
        db.userDao().insertUsuario(user2)
    }

    @Test
    fun testCredencialAndVerificacion1to1() = runBlocking {
        val user = UsuarioEntity(correo = "cred@pulzi.app", nombre = "Juan", universidad = "UPB")
        db.userDao().insertUsuario(user)

        val credencial = CredencialEntity(
            usuarioId = user.id,
            hash = byteArrayOf(1, 2, 3),
            sal = byteArrayOf(4, 5, 6)
        )
        db.userDao().insertCredencial(credencial)

        val fetchedCred = db.userDao().getCredencialByUsuarioId(user.id)
        assertNotNull(fetchedCred)
        assertEquals(user.id, fetchedCred?.usuarioId)

        val verificacion = VerificacionEntity(
            usuarioId = user.id,
            correoUniversitario = "juan@upb.edu.bo",
            estado = VerificationStatus.APPROVED
        )
        db.userDao().insertVerificacion(verificacion)

        val fetchedVerif = db.userDao().getVerificacionByUsuarioId(user.id)
        assertNotNull(fetchedVerif)
        assertEquals(VerificationStatus.APPROVED, fetchedVerif?.estado)
    }

    @Test
    fun testUsuarioTemasUpdate() = runBlocking {
        val user = UsuarioEntity(correo = "temas@pulzi.app", nombre = "Ana", universidad = "UPB")
        db.userDao().insertUsuario(user)

        val tema1 = TemaEntity(nombre = "Música")
        val tema2 = TemaEntity(nombre = "Cultura")
        db.userDao().insertTemas(listOf(tema1, tema2))

        db.userDao().updateUsuarioTemas(user.id, setOf("Música", "Cultura"))

        val misTemas = db.userDao().getTemasByUsuarioId(user.id)
        assertEquals(2, misTemas.size)
    }
}
