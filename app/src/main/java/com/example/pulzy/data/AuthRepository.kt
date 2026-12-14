package com.example.pulzy.data

import com.example.pulzy.model.PerfilCuenta
import com.example.pulzy.model.VerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

interface ProfileRepository {
    suspend fun updateProfile(userId: String, nombre: String, universidad: String, fotoUri: String?, temas: Set<String>): PerfilCuenta
    suspend fun requestVerification(userId: String, correoUniversitario: String): PerfilCuenta
    suspend fun reviewVerification(userId: String, approved: Boolean): PerfilCuenta
}

interface AuthRepository : ProfileRepository {
    suspend fun register(correo: String, password: String, nombre: String, universidad: String, temas: Set<String>): PerfilCuenta
    suspend fun login(correo: String, password: String): PerfilCuenta
    suspend fun sendPasswordResetEmail(correo: String) {}
    suspend fun logout()
    val currentUser: kotlinx.coroutines.flow.Flow<PerfilCuenta?>
    suspend fun findUserById(id: String): PerfilCuenta?
}

class ExpectedFailure(message: String) : IllegalArgumentException(message)

class InMemoryAuthRepository : AuthRepository {
    private class Account(val user: PerfilCuenta, val salt: ByteArray, val hash: ByteArray)
    private val accounts = mutableMapOf<String, Account>()
    private val _currentUser = kotlinx.coroutines.flow.MutableStateFlow<PerfilCuenta?>(null)
    override val currentUser: kotlinx.coroutines.flow.Flow<PerfilCuenta?> = _currentUser

    val currentUserValue: PerfilCuenta? get() = _currentUser.value

    override suspend fun register(
        correo: String, password: String, nombre: String, universidad: String, temas: Set<String>
    ): PerfilCuenta {
        val normalized = correo.trim().lowercase(Locale.ROOT)
        if (nombre.isBlank() || normalized.isBlank() || password.isBlank()) {
            throw ExpectedFailure("Completa el nombre, correo y contraseña.")
        }
        if (!EMAIL.matches(normalized)) throw ExpectedFailure("Introduce un correo válido.")
        if (password.length < 8) throw ExpectedFailure("La contraseña debe tener al menos 8 caracteres.")
        synchronized(accounts) {
            if (accounts.containsKey(normalized)) throw ExpectedFailure("Este correo ya está registrado.")
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derive(password, salt)
        val user = PerfilCuenta(correo = normalized, nombre = nombre.trim(), universidad = universidad.trim(), temas = temas)
        synchronized(accounts) {
            if (accounts.containsKey(normalized)) throw ExpectedFailure("Este correo ya está registrado.")
            accounts[normalized] = Account(user, salt, hash)
            _currentUser.value = user
        }
        return user
    }

    override suspend fun login(correo: String, password: String): PerfilCuenta {
        val normalized = correo.trim().lowercase(Locale.ROOT)
        if (normalized.isBlank() || password.isBlank()) throw ExpectedFailure("Completa el correo y la contraseña.")
        if (!EMAIL.matches(normalized)) throw ExpectedFailure("Introduce un correo válido.")
        val account = synchronized(accounts) { accounts[normalized] }
        // Derivamos incluso si la cuenta no existe para no bloquear la interfaz ni revelar su existencia por tiempo.
        val hash = derive(password, account?.salt ?: ByteArray(16))
        if (account == null || !java.security.MessageDigest.isEqual(account.hash, hash)) {
            throw ExpectedFailure("Correo o contraseña incorrectos.")
        }
        _currentUser.value = account.user
        return account.user
    }

    override suspend fun logout() { _currentUser.value = null }

    override suspend fun findUserById(id: String): PerfilCuenta? = synchronized(accounts) {
        accounts.values.firstOrNull { it.user.id == id }?.user
    }

    private fun replaceCurrent(transform: (PerfilCuenta) -> PerfilCuenta): PerfilCuenta = synchronized(accounts) {
        val current = _currentUser.value ?: throw ExpectedFailure("Inicia sesión para editar tu perfil.")
        val account = accounts[current.correo] ?: throw ExpectedFailure("No se encontró la cuenta.")
        val updated = transform(account.user)
        accounts[current.correo] = Account(updated, account.salt, account.hash)
        _currentUser.value = updated
        updated
    }

    override suspend fun updateProfile(userId: String, nombre: String, universidad: String, fotoUri: String?, temas: Set<String>): PerfilCuenta =
        replaceCurrent { user ->
            if (user.id != userId) throw ExpectedFailure("No tienes permiso para editar este perfil.")
            if (nombre.isBlank()) throw ExpectedFailure("El nombre no puede estar vacío.")
            user.copy(nombre = nombre.trim(), universidad = universidad.trim(), fotoUri = fotoUri, temas = temas)
        }

    override suspend fun requestVerification(userId: String, correoUniversitario: String): PerfilCuenta =
        replaceCurrent { user ->
            if (user.id != userId) throw ExpectedFailure("No tienes permiso para editar este perfil.")
            val email = correoUniversitario.trim().lowercase(Locale.ROOT)
            if (!EMAIL.matches(email)) throw ExpectedFailure("Introduce un correo universitario válido.")
            if (user.verificacion == VerificationStatus.PENDING) throw ExpectedFailure("Ya tienes una solicitud pendiente.")
            user.copy(correoUniversitario = email, verificacion = VerificationStatus.PENDING)
        }

    override suspend fun reviewVerification(userId: String, approved: Boolean): PerfilCuenta =
        replaceCurrent { user ->
            if (user.id != userId) throw ExpectedFailure("No tienes permiso para editar este perfil.")
            if (user.verificacion != VerificationStatus.PENDING) throw ExpectedFailure("No hay una solicitud pendiente.")
            user.copy(verificacion = if (approved) VerificationStatus.APPROVED else VerificationStatus.REJECTED)
        }

    private suspend fun derive(password: String, salt: ByteArray): ByteArray = withContext(Dispatchers.Default) {
        val spec = PBEKeySpec(password.toCharArray(), salt, 100_000, 256)
        try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }

    private companion object {
        val EMAIL = Regex("^[A-Z0-9a-z._%+-]+@[A-Z0-9a-z.-]+\\.[A-Za-z]{2,}$")
    }
}
