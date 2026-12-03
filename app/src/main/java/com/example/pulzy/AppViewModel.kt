package com.example.pulzy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pulzy.data.AuthRepository
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.InMemoryAuthRepository
import com.example.pulzy.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AppUiState(val usuario: Usuario? = null, val busy: Boolean = false, val error: String? = null)

class AppViewModel(
    private val auth: AuthRepository = InMemoryAuthRepository()
) : ViewModel() {
    private val mutableState = MutableStateFlow(AppUiState(usuario = auth.currentUser))
    val state = mutableState.asStateFlow()

    fun register(correo: String, password: String, nombre: String, universidad: String, temas: Set<String>) {
        if (mutableState.value.busy) return
        mutableState.value = mutableState.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val user = auth.register(correo, password, nombre, universidad, temas)
                mutableState.value = AppUiState(usuario = user)
            } catch (e: ExpectedFailure) {
                mutableState.value = AppUiState(error = e.message)
            } catch (e: Exception) {
                mutableState.value = AppUiState(error = "No se pudo crear la cuenta. Inténtalo de nuevo.")
            }
        }
    }

    fun login(correo: String, password: String) {
        if (mutableState.value.busy) return
        mutableState.value = mutableState.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val user = auth.login(correo, password)
                mutableState.value = AppUiState(usuario = user)
            } catch (e: ExpectedFailure) {
                mutableState.value = AppUiState(error = e.message)
            } catch (e: Exception) {
                mutableState.value = AppUiState(error = "No se pudo iniciar sesión. Inténtalo de nuevo.")
            }
        }
    }

    fun logout() {
        auth.logout()
        mutableState.value = AppUiState()
    }

    fun updateUser(user: Usuario) { mutableState.value = mutableState.value.copy(usuario = user) }
    fun clearError() { mutableState.value = mutableState.value.copy(error = null) }
}
