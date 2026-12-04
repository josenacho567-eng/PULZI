package com.example.pulzy.data.repository

import com.example.pulzy.data.AuthRepository
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.local.SessionDataStore
import com.example.pulzy.data.local.dao.UserDao
import com.example.pulzy.data.local.entities.CredencialEntity
import com.example.pulzy.data.local.entities.UsuarioEntity
import com.example.pulzy.data.local.entities.VerificacionEntity
import com.example.pulzy.data.local.mappers.toDomain
import com.example.pulzy.model.PerfilCuenta
import com.example.pulzy.model.VerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

@OptIn(ExperimentalCoroutinesApi::class)
class RoomAuthRepository(
    private val userDao: UserDao,
    private val sessionDataStore: SessionDataStore
) : AuthRepository {

    override val currentUser: Flow<PerfilCuenta?> = observarSesionEnBaseDeDatos().flatMapLatest { userId ->
        if (userId.isNullOrBlank()) {
            flowOf(null)
        } else {
            observarPerfilEnBaseDeDatos(userId)
        }
    }

    override suspend fun register(
        correo: String,
        password: String,
        nombre: String,
        universidad: String,
        temas: Set<String>
    ): PerfilCuenta = withContext(Dispatchers.IO) {
        val normalized = correo.trim().lowercase(Locale.ROOT)
        if (nombre.isBlank() || normalized.isBlank() || password.isBlank()) {
            throw ExpectedFailure("Completa el nombre, correo y contraseña.")
        }
        if (!EMAIL.matches(normalized)) throw ExpectedFailure("Introduce un correo válido.")
        if (password.length < 8) throw ExpectedFailure("La contraseña debe tener al menos 8 caracteres.")

        if (obtenerUsuarioPorCorreoEnBaseDeDatos(normalized) != null) {
            throw ExpectedFailure("Este correo ya está registrado.")
        }

        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derive(password, salt)

        val userEntity = UsuarioEntity(
            correo = normalized,
            nombre = nombre.trim(),
            universidad = universidad.trim()
        )
        val credencialEntity = CredencialEntity(
            usuarioId = userEntity.id,
            hash = hash,
            sal = salt,
            algoritmo = "PBKDF2WithHmacSHA1",
            iteraciones = 100000
        )

        guardarRegistroEnBaseDeDatos(userEntity, credencialEntity, temas)
        userEntity.toDomain(temas = temas)
    }

    override suspend fun login(correo: String, password: String): PerfilCuenta = withContext(Dispatchers.IO) {
        val normalized = correo.trim().lowercase(Locale.ROOT)
        if (normalized.isBlank() || password.isBlank()) throw ExpectedFailure("Completa el correo y la contraseña.")
        if (!EMAIL.matches(normalized)) throw ExpectedFailure("Introduce un correo válido.")

        val userEntity = obtenerUsuarioPorCorreoEnBaseDeDatos(normalized)
        val credencial = userEntity?.let { obtenerCredencialEnBaseDeDatos(it.id) }

        val hash = derive(password, credencial?.sal ?: ByteArray(16))
        if (userEntity == null || credencial == null || !MessageDigest.isEqual(credencial.hash, hash)) {
            throw ExpectedFailure("Correo o contraseña incorrectos.")
        }

        guardarSesionEnBaseDeDatos(userEntity.id)
        cargarPerfilDeBaseDeDatos(userEntity.id) ?: throw ExpectedFailure("No se encontró la cuenta.")
    }

    override suspend fun logout() {
        limpiarSesionEnBaseDeDatos()
    }

    override suspend fun findUserById(id: String): PerfilCuenta? = withContext(Dispatchers.IO) {
        cargarPerfilDeBaseDeDatos(id)
    }

    override suspend fun updateProfile(
        userId: String,
        nombre: String,
        universidad: String,
        fotoUri: String?,
        temas: Set<String>
    ): PerfilCuenta = withContext(Dispatchers.IO) {
        val existing = obtenerUsuarioPorIdEnBaseDeDatos(userId)
            ?: throw ExpectedFailure("No se encontró la cuenta.")
        if (nombre.isBlank()) throw ExpectedFailure("El nombre no puede estar vacío.")

        val updatedEntity = existing.copy(
            nombre = nombre.trim(),
            universidad = universidad.trim(),
            fotoUri = fotoUri
        )
        guardarPerfilEnBaseDeDatos(updatedEntity, temas)

        cargarPerfilDeBaseDeDatos(userId) ?: throw ExpectedFailure("No se pudo actualizar el perfil.")
    }

    override suspend fun requestVerification(userId: String, correoUniversitario: String): PerfilCuenta =
        withContext(Dispatchers.IO) {
            val existing = obtenerUsuarioPorIdEnBaseDeDatos(userId)
                ?: throw ExpectedFailure("No se encontró la cuenta.")
            val email = correoUniversitario.trim().lowercase(Locale.ROOT)
            if (!EMAIL.matches(email)) throw ExpectedFailure("Introduce un correo universitario válido.")

            val currentVerif = obtenerVerificacionEnBaseDeDatos(userId)
            if (currentVerif?.estado == VerificationStatus.PENDING) {
                throw ExpectedFailure("Ya tienes una solicitud pendiente.")
            }

            val verifEntity = VerificacionEntity(
                id = currentVerif?.id ?: java.util.UUID.randomUUID().toString(),
                usuarioId = userId,
                correoUniversitario = email,
                estado = VerificationStatus.PENDING
            )
            val updatedUser = existing.copy(correoUniversitario = email)
            guardarSolicitudVerificacionEnBaseDeDatos(verifEntity, updatedUser)

            cargarPerfilDeBaseDeDatos(userId) ?: throw ExpectedFailure("No se pudo actualizar el perfil.")
        }

    override suspend fun reviewVerification(userId: String, approved: Boolean): PerfilCuenta =
        withContext(Dispatchers.IO) {
            val currentVerif = obtenerVerificacionEnBaseDeDatos(userId)
                ?: throw ExpectedFailure("No hay una solicitud pendiente.")
            if (currentVerif.estado != VerificationStatus.PENDING) {
                throw ExpectedFailure("No hay una solicitud pendiente.")
            }

            val updatedVerif = currentVerif.copy(
                estado = if (approved) VerificationStatus.APPROVED else VerificationStatus.REJECTED
            )
            guardarVerificacionEnBaseDeDatos(updatedVerif)

            cargarPerfilDeBaseDeDatos(userId) ?: throw ExpectedFailure("No se pudo actualizar la verificación.")
        }

    // --- Funciones de base de datos ---

    private fun observarSesionEnBaseDeDatos(): Flow<String?> = sessionDataStore.currentUserId

    private fun observarPerfilEnBaseDeDatos(userId: String): Flow<PerfilCuenta?> = combine(
        userDao.observeUsuarioById(userId),
        userDao.observeVerificacionByUsuarioId(userId),
        userDao.observeTemasByUsuarioId(userId),
        userDao.observeEventosGuardadosIds(userId)
    ) { userEntity, verificacionEntity, temasList, guardadosList ->
        userEntity?.toDomain(
            verificacionStatus = verificacionEntity?.estado ?: VerificationStatus.NONE,
            temas = temasList.toSet(),
            eventosGuardados = guardadosList.toSet()
        )
    }

    private suspend fun obtenerUsuarioPorIdEnBaseDeDatos(userId: String): UsuarioEntity? =
        userDao.getUsuarioById(userId)

    private suspend fun obtenerUsuarioPorCorreoEnBaseDeDatos(correo: String): UsuarioEntity? =
        userDao.getUsuarioByCorreo(correo)

    private suspend fun obtenerCredencialEnBaseDeDatos(userId: String): CredencialEntity? =
        userDao.getCredencialByUsuarioId(userId)

    private suspend fun obtenerVerificacionEnBaseDeDatos(userId: String): VerificacionEntity? =
        userDao.getVerificacionByUsuarioId(userId)

    private suspend fun guardarSesionEnBaseDeDatos(userId: String) {
        sessionDataStore.saveUserId(userId)
    }

    private suspend fun limpiarSesionEnBaseDeDatos() {
        sessionDataStore.clearSession()
    }

    private suspend fun guardarRegistroEnBaseDeDatos(
        userEntity: UsuarioEntity,
        credencialEntity: CredencialEntity,
        temas: Set<String>
    ) {
        userDao.insertUsuario(userEntity)
        userDao.insertCredencial(credencialEntity)
        userDao.updateUsuarioTemas(userEntity.id, temas)
        sessionDataStore.saveUserId(userEntity.id)
    }

    private suspend fun guardarPerfilEnBaseDeDatos(updatedEntity: UsuarioEntity, temas: Set<String>) {
        userDao.insertUsuario(updatedEntity)
        userDao.updateUsuarioTemas(updatedEntity.id, temas)
    }

    private suspend fun guardarVerificacionEnBaseDeDatos(verifEntity: VerificacionEntity) {
        userDao.insertVerificacion(verifEntity)
    }

    private suspend fun guardarSolicitudVerificacionEnBaseDeDatos(
        verifEntity: VerificacionEntity,
        updatedUser: UsuarioEntity
    ) {
        userDao.insertVerificacion(verifEntity)
        userDao.insertUsuario(updatedUser)
    }

    private suspend fun cargarPerfilDeBaseDeDatos(userId: String): PerfilCuenta? {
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

    private suspend fun derive(password: String, salt: ByteArray): ByteArray = withContext(Dispatchers.Default) {
        val spec = PBEKeySpec(password.toCharArray(), salt, 100_000, 256)
        try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private companion object {
        val EMAIL = Regex("^[A-Z0-9a-z._%+-]+@[A-Z0-9a-z.-]+\\.[A-Za-z]{2,}$")
    }
}
