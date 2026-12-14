package com.example.pulzy.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class AuthIdentity(val id: String, val email: String, val name: String)

/** Frontera del SDK para poder probar el ciclo de autenticación sin red ni Android. */
interface IdentitySource {
    val currentIdentity: AuthIdentity?
    val identities: Flow<AuthIdentity?>
    suspend fun register(email: String, password: String, name: String): AuthIdentity
    suspend fun login(email: String, password: String): AuthIdentity
    suspend fun resetPassword(email: String)
    suspend fun updateName(name: String)
    fun signOut()
}

class FirebaseIdentitySource(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : IdentitySource {
    private fun identity() = auth.currentUser?.let {
        AuthIdentity(it.uid, it.email.orEmpty(), it.displayName.orEmpty())
    }
    override val currentIdentity get() = identity()
    override val identities: Flow<AuthIdentity?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(identity()) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun register(email: String, password: String, name: String): AuthIdentity {
        auth.createUserWithEmailAndPassword(email, password).await()
        updateName(name)
        return checkNotNull(identity())
    }

    override suspend fun login(email: String, password: String): AuthIdentity {
        auth.signInWithEmailAndPassword(email, password).await()
        return checkNotNull(identity())
    }

    override suspend fun resetPassword(email: String) {
        auth.sendPasswordResetEmail(email).await()
    }

    override suspend fun updateName(name: String) {
        checkNotNull(auth.currentUser).updateProfile(
            userProfileChangeRequest { displayName = name }
        ).await()
    }

    override fun signOut() = auth.signOut()
}
