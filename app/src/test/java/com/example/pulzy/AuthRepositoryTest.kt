package com.example.pulzy

import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.InMemoryAuthRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AuthRepositoryTest {
    @Test fun registerLoginAndLogout() = runBlocking {
        val repo = InMemoryAuthRepository()
        val user = repo.register(" Ana@UMSA.BO ", "clave-segura", "Ana", "UMSA", setOf("Música"))
        assertEquals("ana@umsa.bo", user.correo)
        assertTrue(user.id.isNotBlank())
        assertEquals(user.id, repo.currentUserValue?.id)
        repo.logout()
        assertNull(repo.currentUserValue)
        assertEquals(user, repo.login("ana@umsa.bo", "clave-segura"))
    }

    @Test fun rejectsEmptyInvalidAndDuplicateEmail() = runBlocking {
        val repo = InMemoryAuthRepository()
        expectFailure("Completa") { repo.register("", "clave-segura", "Ana", "", emptySet()) }
        expectFailure("válido") { repo.register("ana", "clave-segura", "Ana", "", emptySet()) }
        repo.register("ana@umsa.bo", "clave-segura", "Ana", "", emptySet())
        expectFailure("registrado") { repo.register("ANA@UMSA.BO", "clave-segura", "Otra", "", emptySet()) }
    }

    @Test fun rejectsWrongPasswordAndUnknownAccount() = runBlocking {
        val repo = InMemoryAuthRepository()
        repo.register("ana@umsa.bo", "clave-segura", "Ana", "", emptySet())
        repo.logout()
        expectFailure("incorrectos") { repo.login("ana@umsa.bo", "otra-clave") }
        expectFailure("incorrectos") { repo.login("nadie@umsa.bo", "otra-clave") }
        assertNull(repo.currentUserValue)
    }

    private suspend fun expectFailure(message: String, block: suspend () -> Unit) {
        try {
            block()
            fail("Se esperaba un error")
        } catch (e: ExpectedFailure) {
            assertTrue(e.message.orEmpty().contains(message))
        }
    }
}
