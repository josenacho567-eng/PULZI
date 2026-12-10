package com.example.pulzy.data.repository

import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.local.dao.UserDao
import com.example.pulzy.data.local.entities.*
import com.example.pulzy.model.PerfilCuenta
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class FirebaseAuthRepositoryTest {
    private val identity = AuthIdentity("firebase-id", "ana@umsa.bo", "Ana")

    @Test fun sessionWaitsUntilProfileIsPersisted() = runTest {
        val source = FakeIdentitySource(identity)
        val dao = FakeUserDao()
        val gate = CompletableDeferred<Unit>()
        dao.beforeInsert = { gate.await() }
        val repo = FirebaseAuthRepository(dao, identitySource = source, ioDispatcher = StandardTestDispatcher(testScheduler))
        val seen = mutableListOf<PerfilCuenta?>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { repo.currentUser.toList(seen) }
        runCurrent()
        val registration = async { repo.register(identity.email, "clave123", "Ana", "UPB", setOf("Música")) }
        runCurrent()
        assertTrue(seen.none { it != null })
        gate.complete(Unit)
        registration.await()
        runCurrent()
        assertEquals("UPB", seen.last()?.universidad)
        assertEquals(setOf("Música"), seen.last()?.temas)
    }

    @Test fun failedProvisioningSignsOutAndLoginRecoversSameFirebaseAccount() = runTest {
        val source = FakeIdentitySource(identity)
        val dao = FakeUserDao().apply { beforeInsert = { throw IOException("offline") } }
        val repo = FirebaseAuthRepository(dao, identitySource = source, ioDispatcher = StandardTestDispatcher(testScheduler))
        expectFailure { repo.register(identity.email, "clave123", "Ana", "UPB", emptySet()) }
        assertNull(source.currentIdentity)
        dao.beforeInsert = {}
        val recovered = repo.login(identity.email, "clave123")
        assertEquals(identity.id, recovered.id)
        assertNotNull(dao.local.value)
    }

    @Test fun restoredSessionImportsRemoteProfileBeforePublishing() = runTest {
        val source = FakeIdentitySource(identity).apply { state.value = identity }
        val dao = FakeUserDao().apply {
            remote = UsuarioEntity(id = identity.id, correo = identity.email, nombre = "Ana remota", universidad = "UPB")
        }
        val repo = FirebaseAuthRepository(dao, identitySource = source, ioDispatcher = StandardTestDispatcher(testScheduler))
        val profile = repo.currentUser.filterNotNull().first()
        assertEquals("Ana remota", profile.nombre)
        assertEquals("UPB", profile.universidad)
        assertNotNull(dao.local.value)
    }

    @Test fun legacyAccountIsNeverLinkedByEmailOrOverwritten() = runTest {
        val source = FakeIdentitySource(identity)
        val legacy = UsuarioEntity(id = "old-id", correo = identity.email, nombre = "Ana antigua", universidad = "UPB")
        val dao = FakeUserDao().apply { remote = legacy }
        val repo = FirebaseAuthRepository(dao, identitySource = source, ioDispatcher = StandardTestDispatcher(testScheduler))
        expectFailure { repo.login(identity.email, "clave123") }
        assertNull(source.currentIdentity)
        assertEquals("old-id", dao.remote?.id)
        assertNull(dao.local.value)
    }

    @Test fun cancellationSignsOutWithoutPublishingIncompleteAccount() = runTest {
        val source = FakeIdentitySource(identity)
        val dao = FakeUserDao().apply { beforeInsert = { awaitCancellation() } }
        val repo = FirebaseAuthRepository(dao, identitySource = source, ioDispatcher = StandardTestDispatcher(testScheduler))
        val registration = launch { repo.register(identity.email, "clave123", "Ana", "", emptySet()) }
        runCurrent()
        registration.cancelAndJoin()
        assertNull(source.currentIdentity)
        assertNull(dao.local.value)
    }

    @Test fun favoritesEndpointDoesNotBlockLoginAndSelfApprovalIsRejected() = runTest {
        val source = FakeIdentitySource(identity)
        val dao = FakeUserDao().apply {
            local.value = UsuarioEntity(id = identity.id, correo = identity.email, nombre = "Ana", universidad = "")
        }
        val repo = FirebaseAuthRepository(dao, identitySource = source, ioDispatcher = StandardTestDispatcher(testScheduler))
        assertEquals(identity.id, repo.login(identity.email, "clave123").id)
        assertEquals(identity.id, repo.currentUser.filterNotNull().first().id)
        assertNotNull(source.currentIdentity)
        expectFailure { repo.reviewVerification(identity.id, true) }
        expectFailure { repo.updateProfile("another-user", "Ana", "", null, emptySet()) }
    }

    private suspend fun expectFailure(action: suspend () -> Unit) {
        try {
            action()
            fail("Se esperaba ExpectedFailure")
        } catch (_: ExpectedFailure) {
            // Expected.
        }
    }

    private class FakeIdentitySource(private val identity: AuthIdentity) : IdentitySource {
        val state = MutableStateFlow<AuthIdentity?>(null)
        override val identities = state
        override val currentIdentity get() = state.value
        override suspend fun register(email: String, password: String, name: String): AuthIdentity {
            state.value = identity
            return identity
        }
        override suspend fun login(email: String, password: String): AuthIdentity {
            state.value = identity
            return identity
        }
        override suspend fun resetPassword(email: String) = Unit
        override suspend fun updateName(name: String) = Unit
        override fun signOut() { state.value = null }
    }

    private class FakeUserDao : UserDao() {
        val local = MutableStateFlow<UsuarioEntity?>(null)
        var remote: UsuarioEntity? = null
        var beforeInsert: suspend () -> Unit = {}
        private val topics = MutableStateFlow<List<String>>(emptyList())
        override suspend fun getUsuarioById(id: String): UsuarioEntity? =
            local.value?.takeIf { it.id == id } ?: remote?.takeIf { it.id == id }?.also { local.value = it }
        override suspend fun getUsuarioByCorreo(correo: String) =
            local.value?.takeIf { it.correo == correo } ?: remote?.takeIf { it.correo == correo }
        override suspend fun insertUsuario(usuario: UsuarioEntity) { beforeInsert(); remote = usuario; local.value = usuario }
        override suspend fun upsertUsuario(usuario: UsuarioEntity) { remote = usuario; local.value = usuario }
        override fun observeUsuarioById(id: String) = local.map { it?.takeIf { user -> user.id == id } }
        override suspend fun getVerificacionByUsuarioId(usuarioId: String): VerificacionEntity? = null
        override fun observeVerificacionByUsuarioId(usuarioId: String) = flowOf<VerificacionEntity?>(null)
        override suspend fun insertVerificacion(verificacion: VerificacionEntity) = Unit
        override suspend fun getTemasByUsuarioId(usuarioId: String) = topics.value
        override fun observeTemasByUsuarioId(usuarioId: String) = topics
        override suspend fun updateUsuarioTemas(usuarioId: String, temasNombres: Set<String>) { topics.value = temasNombres.toList() }
        override fun observeTemas() = flowOf(emptyList<TemaEntity>())
        override suspend fun getTodosTemas() = emptyList<TemaEntity>()
        override suspend fun insertTemas(temas: List<TemaEntity>) = Unit
        override suspend fun deleteTemasByUsuarioId(usuarioId: String) = Unit
        override suspend fun insertUsuarioTemas(usuarioTemas: List<UsuarioTemaEntity>) = Unit
        override suspend fun insertCredencial(credencial: CredencialEntity) = Unit
        override suspend fun getCredencialByUsuarioId(usuarioId: String): CredencialEntity? = null
        override suspend fun getEventosGuardadosIds(usuarioId: String): List<String> = throw IOException("offline")
        override fun observeEventosGuardadosIds(usuarioId: String) = flow<List<String>> { throw IOException("offline") }
        override fun observeTodosEventosGuardados() = flowOf(emptyList<EventoGuardadoEntity>())
        override suspend fun insertEventoGuardado(guardado: EventoGuardadoEntity) = Unit
        override suspend fun deleteEventoGuardado(usuarioId: String, eventoId: String) = Unit
    }
}
