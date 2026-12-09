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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class FirebaseAuthRepository(
    private val userDao: UserDao,
    private val sessionDataStore: SessionDataStore? = null,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : AuthRepository {

    /** Usuario autenticado síncronamente en Firebase, o null si no hay sesión. */
    fun currentFirebaseUser(): FirebaseUser? = auth.currentUser

    /** Emite el perfil cada vez que se inicia o cierra sesión en Firebase (null = sin sesión). */
    override val currentUser: Flow<PerfilCuenta?> = observarSesionFirebase().flatMapLatest { fbUser ->
        if (fbUser == null) {
            sessionDataStore?.clearSession()
            flowOf(null)
        } else {
            sessionDataStore?.saveUserId(fbUser.uid)
            observarPerfil(fbUser)
        }
    }

    override suspend fun register(
        correo: String,
        password: String,
        nombre: String,
        universidad: String,
        temas: Set<String>
    ): PerfilCuenta {
        val normalized = correo.trim().lowercase(Locale.ROOT)
        if (nombre.isBlank() || normalized.isBlank() || password.isBlank()) {
            throw ExpectedFailure("Completa el nombre, correo y contraseña.")
        }
        if (!EMAIL.matches(normalized)) throw ExpectedFailure("Introduce un correo válido.")
        if (password.length < 6) throw ExpectedFailure("La contraseña debe tener al menos 6 caracteres.")

        val fbUser = ejecutarFirebase {
            val result = auth.createUserWithEmailAndPassword(normalized, password).await()
            val user = result.user ?: throw IllegalStateException("Firebase no devolvió usuario.")
            user.updateProfile(
                userProfileChangeRequest { displayName = nombre.trim() }
            ).await()
            user
        }

        val entity = UsuarioEntity(
            id = fbUser.uid,
            correo = normalized,
            nombre = nombre.trim(),
            universidad = universidad.trim()
        )
        withContext(Dispatchers.IO) {
            if (userDao.getUsuarioById(fbUser.uid) == null) {
                userDao.insertUsuario(entity)
            } else {
                userDao.upsertUsuario(entity)
            }
            userDao.updateUsuarioTemas(fbUser.uid, temas)
        }
        sessionDataStore?.saveUserId(fbUser.uid)
        return entity.toDomain(temas = temas)
    }

    override suspend fun login(correo: String, password: String): PerfilCuenta {
        val normalized = correo.trim().lowercase(Locale.ROOT)
        if (normalized.isBlank() || password.isBlank()) {
            throw ExpectedFailure("Completa el correo y la contraseña.")
        }
        if (!EMAIL.matches(normalized)) throw ExpectedFailure("Introduce un correo válido.")

        val fbUser = ejecutarFirebase {
            auth.signInWithEmailAndPassword(normalized, password).await().user
                ?: throw IllegalStateException("Firebase no devolvió usuario.")
        }

        sessionDataStore?.saveUserId(fbUser.uid)
        return withContext(Dispatchers.IO) {
            cargarPerfil(fbUser.uid) ?: PerfilCuenta(
                id = fbUser.uid,
                correo = fbUser.email.orEmpty(),
                nombre = fbUser.displayName?.takeIf { it.isNotBlank() } ?: "Estudiante PULZI"
            ).also { fallback ->
                userDao.insertUsuario(
                    UsuarioEntity(
                        id = fallback.id,
                        correo = fallback.correo,
                        nombre = fallback.nombre,
                        universidad = fallback.universidad
                    )
                )
            }
        }
    }

    override suspend fun sendPasswordResetEmail(correo: String) {
        val normalized = correo.trim().lowercase(Locale.ROOT)
        if (!EMAIL.matches(normalized)) throw ExpectedFailure("Introduce un correo válido.")
        ejecutarFirebase {
            auth.sendPasswordResetEmail(normalized).await()
        }
    }

    override suspend fun logout() {
        auth.signOut()
        sessionDataStore?.clearSession()
    }

    override suspend fun findUserById(id: String): PerfilCuenta? = withContext(Dispatchers.IO) {
        cargarPerfil(id)
    }

    override suspend fun updateProfile(
        userId: String,
        nombre: String,
        universidad: String,
        fotoUri: String?,
        temas: Set<String>
    ): PerfilCuenta = withContext(Dispatchers.IO) {
        val existing = userDao.getUsuarioById(userId)
            ?: throw ExpectedFailure("No se encontró la cuenta.")
        if (nombre.isBlank()) throw ExpectedFailure("El nombre no puede estar vacío.")

        val updated = existing.copy(
            nombre = nombre.trim(),
            universidad = universidad.trim(),
            fotoUri = fotoUri
        )
        userDao.upsertUsuario(updated)
        userDao.updateUsuarioTemas(userId, temas)
        cargarPerfil(userId) ?: throw ExpectedFailure("No se pudo actualizar el perfil.")
    }

    override suspend fun requestVerification(userId: String, correoUniversitario: String): PerfilCuenta =
        withContext(Dispatchers.IO) {
            val existing = userDao.getUsuarioById(userId)
                ?: throw ExpectedFailure("No se encontró la cuenta.")
            val email = correoUniversitario.trim().lowercase(Locale.ROOT)
            if (!EMAIL.matches(email)) throw ExpectedFailure("Introduce un correo universitario válido.")

            val currentVerif = userDao.getVerificacionByUsuarioId(userId)
            if (currentVerif?.estado == VerificationStatus.PENDING) {
                throw ExpectedFailure("Ya tienes una solicitud pendiente.")
            }

            userDao.insertVerificacion(
                VerificacionEntity(
                    id = currentVerif?.id ?: UUID.randomUUID().toString(),
                    usuarioId = userId,
                    correoUniversitario = email,
                    estado = VerificationStatus.PENDING
                )
            )
            userDao.upsertUsuario(existing.copy(correoUniversitario = email))
            cargarPerfil(userId) ?: throw ExpectedFailure("No se pudo actualizar el perfil.")
        }

    override suspend fun reviewVerification(userId: String, approved: Boolean): PerfilCuenta =
        withContext(Dispatchers.IO) {
            val currentVerif = userDao.getVerificacionByUsuarioId(userId)
                ?: throw ExpectedFailure("No hay una solicitud pendiente.")
            if (currentVerif.estado != VerificationStatus.PENDING) {
                throw ExpectedFailure("No hay una solicitud pendiente.")
            }
            userDao.insertVerificacion(
                currentVerif.copy(
                    estado = if (approved) VerificationStatus.APPROVED else VerificationStatus.REJECTED
                )
            )
            cargarPerfil(userId) ?: throw ExpectedFailure("No se pudo actualizar la verificación.")
        }

    private fun observarSesionFirebase(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    private fun observarPerfil(fbUser: FirebaseUser): Flow<PerfilCuenta?> = combine(
        userDao.observeUsuarioById(fbUser.uid),
        userDao.observeVerificacionByUsuarioId(fbUser.uid),
        userDao.observeTemasByUsuarioId(fbUser.uid),
        userDao.observeEventosGuardadosIds(fbUser.uid).catch { error ->
            // Los favoritos remotos no deben interrumpir la observación de la sesión.
            if (error is java.io.IOException || error is retrofit2.HttpException) {
                emit(emptyList())
            } else {
                throw error
            }
        }
    ) { userEntity, verif, temas, guardados ->
        userEntity?.toDomain(
            verificacionStatus = verif?.estado ?: VerificationStatus.NONE,
            temas = temas.toSet(),
            eventosGuardados = guardados.toSet()
        ) ?: PerfilCuenta(
            id = fbUser.uid,
            correo = fbUser.email.orEmpty(),
            nombre = fbUser.displayName?.takeIf { it.isNotBlank() } ?: "Estudiante PULZI"
        )
    }

    private suspend fun cargarPerfil(userId: String): PerfilCuenta? {
        val userEntity = userDao.getUsuarioById(userId) ?: return null
        val verif = userDao.getVerificacionByUsuarioId(userId)
        val temas = userDao.getTemasByUsuarioId(userId)
        val guardados = userDao.getEventosGuardadosIds(userId)
        return userEntity.toDomain(
            verificacionStatus = verif?.estado ?: VerificationStatus.NONE,
            temas = temas.toSet(),
            eventosGuardados = guardados.toSet()
        )
    }

    /** Ejecuta la llamada a Firebase y traduce cualquier excepción a [ExpectedFailure]. */
    private suspend fun <T> ejecutarFirebase(bloque: suspend () -> T): T =
        try {
            bloque()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw ExpectedFailure(traducir(e))
        }

    private fun traducir(e: Exception): String = when (e) {
        is FirebaseAuthWeakPasswordException -> "La contraseña es muy débil. Usa al menos 6 caracteres."
        is FirebaseAuthUserCollisionException -> "Ya existe una cuenta con ese correo."
        is FirebaseAuthInvalidUserException -> "No existe una cuenta con ese correo."
        is FirebaseAuthInvalidCredentialsException -> "Correo o contraseña incorrectos."
        is FirebaseNetworkException -> "No hay conexión a internet. Revisa tu red e inténtalo de nuevo."
        else -> "No se pudo completar la operación. Inténtalo de nuevo."
    }

    private companion object {
        val EMAIL = Regex("^[A-Z0-9a-z._%+-]+@[A-Z0-9a-z.-]+\\.[A-Za-z]{2,}$")
    }
}
