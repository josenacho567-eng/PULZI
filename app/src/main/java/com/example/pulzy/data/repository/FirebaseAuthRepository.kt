package com.example.pulzy.data.repository

import com.example.pulzy.data.AuthRepository
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.local.SessionDataStore
import com.example.pulzy.data.local.dao.UserDao
import com.example.pulzy.data.local.entities.UsuarioEntity
import com.example.pulzy.data.local.entities.VerificacionEntity
import com.example.pulzy.data.local.mappers.toDomain
import com.example.pulzy.model.PerfilCuenta
import com.example.pulzy.model.VerificationStatus
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class FirebaseAuthRepository(
    private val userDao: UserDao,
    private val sessionDataStore: SessionDataStore? = null,
    private val identitySource: IdentitySource = FirebaseIdentitySource(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AuthRepository {
    private val operations = Mutex()
    private val provisioning = MutableStateFlow(false)

    // Firebase inicia sesión al crear una cuenta. No publicar ese estado hasta guardar su perfil.
    override val currentUser: Flow<PerfilCuenta?> =
        combine(identitySource.identities, provisioning) { identity, pending ->
            if (pending) null else identity
        }.distinctUntilChanged().flatMapLatest { identity ->
            flow {
                if (identity == null) {
                    sessionDataStore?.clearSession()
                    emit(null)
                } else {
                    operations.withLock {
                        withContext(ioDispatcher) { ensureProfile(identity) }
                    }
                    if (identitySource.currentIdentity?.id == identity.id) {
                        sessionDataStore?.saveUserId(identity.id)
                        emitAll(observeProfile(identity.id))
                    } else {
                        emit(null)
                    }
                }
            }.catch { error ->
                if (error is CancellationException) throw error
                // Un fallo al restaurar no deja una sesión provisional ni mata el collector.
                clearSession()
                emit(null)
            }
        }

    override suspend fun register(
        correo: String, password: String, nombre: String,
        universidad: String, temas: Set<String>
    ): PerfilCuenta {
        val email = validate(correo, password)
        if (nombre.isBlank()) throw ExpectedFailure("Completa el nombre, correo y contraseña.")
        if (password.length < 6) throw ExpectedFailure("La contraseña debe tener al menos 6 caracteres.")
        return authenticate {
            val existing = userDao.getUsuarioByCorreo(email)
            if (existing != null) {
                throw ExpectedFailure("Este correo ya tiene una cuenta. Inicia sesión; si es una cuenta anterior, solicita su migración.")
            }
            val identity = firebase { identitySource.register(email, password, nombre.trim()) }
            try {
                ensureProfile(identity, universidad.trim(), temas)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                throw ExpectedFailure("La cuenta se creó, pero no se pudo completar el perfil. Inicia sesión para recuperarla y revisa tus datos.")
            }
        }
    }

    override suspend fun login(correo: String, password: String): PerfilCuenta {
        val email = validate(correo, password)
        return authenticate {
            val identity = firebase { identitySource.login(email, password) }
            ensureProfile(identity)
        }
    }

    private suspend fun authenticate(action: suspend () -> PerfilCuenta): PerfilCuenta =
        operations.withLock {
            provisioning.value = true
            try {
                val profile = withContext(ioDispatcher) { action() }
                sessionDataStore?.saveUserId(profile.id)
                profile
            } catch (error: Exception) {
                clearSession()
                throw error
            } finally {
                provisioning.value = false
            }
        }

    private suspend fun clearSession() = withContext(NonCancellable) {
        identitySource.signOut()
        sessionDataStore?.clearSession()
        Unit
    }

    private suspend fun ensureProfile(
        identity: AuthIdentity,
        universidad: String = "",
        temas: Set<String>? = null
    ): PerfilCuenta {
        val existing = userDao.getUsuarioById(identity.id)
        if (existing == null) {
            // Nunca vincular cuentas antiguas por coincidencia de correo: sus relaciones necesitan
            // una migración de identidad verificada en el servidor.
            val legacy = userDao.getUsuarioByCorreo(identity.email)
            if (legacy != null && legacy.id != identity.id) {
                throw ExpectedFailure("Tu cuenta anterior necesita una migración. No se modificaron tus reservas ni pagos.")
            }
            userDao.insertUsuario(UsuarioEntity(
                id = identity.id,
                correo = identity.email,
                nombre = identity.name.ifBlank { "Estudiante PULZI" },
                universidad = universidad
            ))
        }
        if (temas != null) userDao.updateUsuarioTemas(identity.id, temas)
        return cargarPerfil(identity.id) ?: throw ExpectedFailure("No se pudo cargar el perfil.")
    }

    override suspend fun sendPasswordResetEmail(correo: String) {
        val email = correo.trim().lowercase(Locale.ROOT)
        if (!EMAIL.matches(email)) throw ExpectedFailure("Introduce un correo válido.")
        firebase { identitySource.resetPassword(email) }
    }

    override suspend fun logout() = operations.withLock { clearSession() }

    override suspend fun findUserById(id: String): PerfilCuenta? = withContext(ioDispatcher) {
        cargarPerfil(id)
    }

    private fun requireOwner(userId: String) {
        if (identitySource.currentIdentity?.id != userId) {
            throw ExpectedFailure("Inicia sesión con la cuenta que quieres modificar.")
        }
    }

    override suspend fun updateProfile(
        userId: String, nombre: String, universidad: String, fotoUri: String?, temas: Set<String>
    ): PerfilCuenta = withContext(ioDispatcher) {
        requireOwner(userId)
        if (nombre.isBlank()) throw ExpectedFailure("El nombre no puede estar vacío.")
        val existing = userDao.getUsuarioById(userId) ?: throw ExpectedFailure("No se encontró la cuenta.")
        firebase { identitySource.updateName(nombre.trim()) }
        userDao.upsertUsuario(existing.copy(
            nombre = nombre.trim(), universidad = universidad.trim(), fotoUri = fotoUri
        ))
        userDao.updateUsuarioTemas(userId, temas)
        cargarPerfil(userId) ?: throw ExpectedFailure("No se pudo actualizar el perfil.")
    }

    override suspend fun requestVerification(userId: String, correoUniversitario: String): PerfilCuenta =
        withContext(ioDispatcher) {
            requireOwner(userId)
            val email = correoUniversitario.trim().lowercase(Locale.ROOT)
            if (!EMAIL.matches(email)) throw ExpectedFailure("Introduce un correo universitario válido.")
            val existing = userDao.getUsuarioById(userId) ?: throw ExpectedFailure("No se encontró la cuenta.")
            val verification = userDao.getVerificacionByUsuarioId(userId)
            if (verification?.estado == VerificationStatus.PENDING) {
                throw ExpectedFailure("Ya tienes una solicitud pendiente.")
            }
            userDao.insertVerificacion(VerificacionEntity(
                id = verification?.id ?: UUID.randomUUID().toString(),
                usuarioId = userId, correoUniversitario = email, estado = VerificationStatus.PENDING
            ))
            userDao.upsertUsuario(existing.copy(correoUniversitario = email))
            cargarPerfil(userId) ?: throw ExpectedFailure("No se pudo actualizar el perfil.")
        }

    override suspend fun reviewVerification(userId: String, approved: Boolean): PerfilCuenta {
        throw ExpectedFailure("La verificación debe aprobarla un administrador desde el servidor.")
    }

    private fun observeProfile(id: String): Flow<PerfilCuenta?> = combine(
        userDao.observeUsuarioById(id),
        userDao.observeVerificacionByUsuarioId(id),
        userDao.observeTemasByUsuarioId(id),
        userDao.observeEventosGuardadosIds(id).catch { error ->
            if (error is CancellationException) throw error
            // Un error del recurso favoritos no invalida la identidad autenticada.
            emit(emptyList())
        }
    ) { entity, verification, topics, saved ->
        entity?.toDomain(
            verificacionStatus = verification?.estado ?: VerificationStatus.NONE,
            temas = topics.toSet(), eventosGuardados = saved.toSet()
        )
    }

    private suspend fun cargarPerfil(id: String): PerfilCuenta? {
        val entity = userDao.getUsuarioById(id) ?: return null
        // La importación inicial ya trajo verificación e intereses a Room.
        val verification = userDao.observeVerificacionByUsuarioId(id).first()
        val topics = userDao.getTemasByUsuarioId(id)
        // Los favoritos se actualizan por su flujo; no bloquear autenticación con otra llamada HTTP.
        return entity.toDomain(
            verificacionStatus = verification?.estado ?: VerificationStatus.NONE,
            temas = topics.toSet()
        )
    }

    private fun validate(correo: String, password: String): String {
        val email = correo.trim().lowercase(Locale.ROOT)
        if (email.isBlank() || password.isBlank()) throw ExpectedFailure("Completa el correo y la contraseña.")
        if (!EMAIL.matches(email)) throw ExpectedFailure("Introduce un correo válido.")
        return email
    }

    private suspend fun <T> firebase(action: suspend () -> T): T = try {
        action()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw ExpectedFailure(when (e) {
            is FirebaseAuthWeakPasswordException -> "La contraseña es muy débil. Usa al menos 6 caracteres."
            is FirebaseAuthUserCollisionException -> "Ya existe una cuenta con ese correo. Inicia sesión o recupera tu contraseña."
            is FirebaseAuthInvalidUserException,
            is FirebaseAuthInvalidCredentialsException -> "Correo o contraseña incorrectos. Las cuentas anteriores requieren migración."
            is FirebaseNetworkException -> "No hay conexión a internet. Revisa tu red e inténtalo de nuevo."
            else -> "No se pudo completar la operación. Inténtalo de nuevo."
        })
    }

    private companion object {
        val EMAIL = Regex("^[A-Z0-9a-z._%+-]+@[A-Z0-9a-z.-]+\\.[A-Za-z]{2,}$")
    }
}
