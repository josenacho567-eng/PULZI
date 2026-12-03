package com.example.pulzy.data

import com.example.pulzy.model.Usuario
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

interface AuthRepository {
    suspend fun register(correo: String, password: String, nombre: String, universidad: String, temas: Set<String>): Usuario
    suspend fun login(correo: String, password: String): Usuario
    fun logout()
    val currentUser: Usuario?
}

class ExpectedFailure(message: String) : IllegalArgumentException(message)

class InMemoryAuthRepository : AuthRepository {
    private data class Account(val user: Usuario, val salt: ByteArray, val hash: ByteArray)
    private val accounts = mutableMapOf<String, Account>()
    override var currentUser: Usuario? = null
        private set

    override suspend fun register(
        correo: String, password: String, nombre: String, universidad: String, temas: Set<String>
    ): Usuario {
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
        val user = Usuario(correo = normalized, nombre = nombre.trim(), universidad = universidad.trim(), temas = temas)
        synchronized(accounts) {
            if (accounts.containsKey(normalized)) throw ExpectedFailure("Este correo ya está registrado.")
            accounts[normalized] = Account(user, salt, hash)
            currentUser = user
        }
        return user
    }

    override suspend fun login(correo: String, password: String): Usuario {
        val normalized = correo.trim().lowercase(Locale.ROOT)
        if (normalized.isBlank() || password.isBlank()) throw ExpectedFailure("Completa el correo y la contraseña.")
        if (!EMAIL.matches(normalized)) throw ExpectedFailure("Introduce un correo válido.")
        val account = synchronized(accounts) { accounts[normalized] }
        // Derivamos incluso si la cuenta no existe para no bloquear la interfaz ni revelar su existencia por tiempo.
        val hash = derive(password, account?.salt ?: ByteArray(16))
        if (account == null || !java.security.MessageDigest.isEqual(account.hash, hash)) {
            throw ExpectedFailure("Correo o contraseña incorrectos.")
        }
        currentUser = account.user
        return account.user
    }

    override fun logout() { currentUser = null }

    private suspend fun derive(password: String, salt: ByteArray): ByteArray = withContext(Dispatchers.Default) {
        val spec = PBEKeySpec(password.toCharArray(), salt, 100_000, 256)
        try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }

    private companion object {
        val EMAIL = Regex("^[A-Z0-9a-z._%+-]+@[A-Z0-9a-z.-]+\\.[A-Za-z]{2,}$")
    }
}
