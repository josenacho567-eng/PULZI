package com.example.pulzy.ui.Auth

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pulzy.data.AuthRepository
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.di.DatabaseContainer
import com.example.pulzy.model.PerfilCuenta
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado inmutable del formulario de inicio de sesión y registro. */
data class AuthUiState(
    val nombre: String = "",
    val universidad: String = "UMSA",
    val temas: Set<String> = setOf("Música", "Cultura", "Comunidad"),
    val email: String = "",
    val contrasena: String = "",
    val modoRegistro: Boolean = false,
    val mostrarContrasena: Boolean = false,
    val cargando: Boolean = false,
    val error: String? = null,
    val info: String? = null
)

class AuthViewModel @JvmOverloads constructor(
    application: Application,
    private val repositorio: AuthRepository = DatabaseContainer.authRepository(application)
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState

    /**
     * Usuario con sesión abierta (null si no hay).
     */
    val usuario: StateFlow<PerfilCuenta?> = repositorio.currentUser
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun onNombreCambia(valor: String) = _uiState.update { it.copy(nombre = valor, error = null, info = null) }

    fun onUniversidadCambia(valor: String) = _uiState.update { it.copy(universidad = valor, error = null, info = null) }

    fun onTemasCambia(valor: Set<String>) = _uiState.update { it.copy(temas = valor, error = null, info = null) }

    fun onEmailCambia(valor: String) = _uiState.update { it.copy(email = valor, error = null, info = null) }

    fun onContrasenaCambia(valor: String) = _uiState.update { it.copy(contrasena = valor, error = null, info = null) }

    fun alternarMostrarContrasena() = _uiState.update { it.copy(mostrarContrasena = !it.mostrarContrasena) }

    fun alternarModo() = _uiState.update { it.copy(modoRegistro = !it.modoRegistro, error = null, info = null) }

    fun enviar() {
        val estado = _uiState.value
        val email = estado.email.trim()
        validar(email, estado.contrasena)?.let { mensaje ->
            _uiState.update { it.copy(error = mensaje) }
            return
        }
        _uiState.update { it.copy(cargando = true, error = null, info = null) }
        viewModelScope.launch {
            try {
                if (estado.modoRegistro) {
                    val nombreEfectivo = estado.nombre.trim()
                        .ifBlank { email.substringBefore('@').ifBlank { "Estudiante PULZI" } }
                    repositorio.register(
                        correo = email,
                        password = estado.contrasena,
                        nombre = nombreEfectivo,
                        universidad = estado.universidad,
                        temas = estado.temas
                    )
                } else {
                    repositorio.login(correo = email, password = estado.contrasena)
                }
                // Si sale bien no hay nada más que hacer aquí: `usuario` cambia y la navegación reacciona.
                _uiState.update { it.copy(cargando = false, contrasena = "") }
            } catch (e: ExpectedFailure) {
                _uiState.update { it.copy(cargando = false, error = e.message) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(cargando = false, error = "No se pudo completar la operación. Inténtalo de nuevo.")
                }
            }
        }
    }

    fun recuperarContrasena() {
        val email = _uiState.value.email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.update { it.copy(error = "Escribe tu correo para enviarte el enlace de recuperación.") }
            return
        }
        _uiState.update { it.copy(cargando = true, error = null, info = null) }
        viewModelScope.launch {
            try {
                repositorio.sendPasswordResetEmail(email)
                _uiState.update {
                    it.copy(cargando = false, info = "Te enviamos un correo para restablecer la contraseña.")
                }
            } catch (e: ExpectedFailure) {
                _uiState.update { it.copy(cargando = false, error = e.message) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(cargando = false, error = "No se pudo enviar el correo de recuperación.")
                }
            }
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            try {
                repositorio.logout()
                _uiState.value = AuthUiState()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "No se pudo cerrar sesión.") }
            }
        }
    }

    /** Validación en el teléfono: ahorra una llamada a Firebase cuando el dato es obviamente malo. */
    private fun validar(email: String, contrasena: String): String? = when {
        !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Escribe un correo válido."
        contrasena.length < 6 -> "La contraseña debe tener al menos 6 caracteres."
        else -> null
    }
}
