package com.example.pulzy

import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.InMemoryAuthRepository
import com.example.pulzy.model.VerificationStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ProfileRepositoryTest {
    @Test fun editsPersistAfterLogin() = runBlocking {
        val repo = InMemoryAuthRepository()
        val user = repo.register("ana@umsa.bo", "clave-segura", "Ana", "UMSA", emptySet())
        val edited = repo.updateProfile(user.id, "Ana María", "UCB", "content://foto", setOf("Música"))
        repo.logout()
        assertEquals(edited, repo.login("ana@umsa.bo", "clave-segura"))
        assertEquals(user.id, edited.id)
        assertEquals("content://foto", edited.fotoUri)
    }

    @Test fun verificationIsOnlyLocalReviewAndRejectsInvalidRequests() = runBlocking {
        val repo = InMemoryAuthRepository()
        val user = repo.register("ana@umsa.bo", "clave-segura", "Ana", "UMSA", emptySet())
        expectFailure { repo.updateProfile(user.id, " ", "UMSA", null, emptySet()) }
        expectFailure { repo.requestVerification(user.id, "incorrecto") }
        val pending = repo.requestVerification(user.id, "ana@universidad.bo")
        assertEquals(VerificationStatus.PENDING, pending.verificacion)
        expectFailure { repo.requestVerification(user.id, "ana@universidad.bo") }
        assertEquals(VerificationStatus.REJECTED, repo.reviewVerification(user.id, false).verificacion)
        assertEquals(VerificationStatus.PENDING, repo.requestVerification(user.id, "ana@universidad.bo").verificacion)
        assertEquals(VerificationStatus.APPROVED, repo.reviewVerification(user.id, true).verificacion)
        expectFailure { repo.reviewVerification(user.id, true) }
    }

    private suspend fun expectFailure(block: suspend () -> Unit) {
        try { block(); fail("Se esperaba rechazo") } catch (_: ExpectedFailure) {}
    }
}
