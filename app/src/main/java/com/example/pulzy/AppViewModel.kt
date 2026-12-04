package com.example.pulzy

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pulzy.data.AuthRepository
import com.example.pulzy.data.EventRepository
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.di.DatabaseContainer
import com.example.pulzy.model.Event
import com.example.pulzy.model.PerfilCuenta
import com.example.pulzy.model.VenueRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

data class AppUiState(
    val usuario: PerfilCuenta? = null,
    val busy: Boolean = false,
    val error: String? = null,
    val eventQuery: String = "",
    val eventFilter: String = "Todos"
)

class AppViewModel @JvmOverloads constructor(
    application: Application,
    private val auth: AuthRepository = DatabaseContainer.authRepository(application),
    private val events: EventRepository = DatabaseContainer.eventRepository(application)
) : AndroidViewModel(application) {

    val eventStore = events.state

    private val mutableState = MutableStateFlow(AppUiState())
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            auth.currentUser.collect { user ->
                mutableState.value = mutableState.value.copy(usuario = user)
            }
        }
    }

    fun register(correo: String, password: String, nombre: String, universidad: String, temas: Set<String>) {
        if (mutableState.value.busy) return
        mutableState.value = mutableState.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val user = auth.register(correo, password, nombre, universidad, temas)
                mutableState.value = mutableState.value.copy(busy = false, usuario = user, error = null)
            } catch (e: ExpectedFailure) {
                mutableState.value = mutableState.value.copy(busy = false, error = e.message)
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(busy = false, error = "No se pudo crear la cuenta. Inténtalo de nuevo.")
            }
        }
    }

    fun login(correo: String, password: String) {
        if (mutableState.value.busy) return
        mutableState.value = mutableState.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val user = auth.login(correo, password)
                mutableState.value = mutableState.value.copy(busy = false, usuario = user, error = null)
            } catch (e: ExpectedFailure) {
                mutableState.value = mutableState.value.copy(busy = false, error = e.message)
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(busy = false, error = "No se pudo iniciar sesión. Inténtalo de nuevo.")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                auth.logout()
                mutableState.value = AppUiState()
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(error = "No se pudo cerrar sesión.")
            }
        }
    }

    fun updateProfile(nombre: String, universidad: String, fotoUri: String?, temas: Set<String>) {
        val user = mutableState.value.usuario ?: return
        changeProfile { auth.updateProfile(user.id, nombre, universidad, fotoUri, temas) }
    }

    fun requestVerification(correo: String) {
        val user = mutableState.value.usuario ?: return
        changeProfile { auth.requestVerification(user.id, correo) }
    }

    fun reviewVerification(approved: Boolean) {
        val user = mutableState.value.usuario ?: return
        changeProfile { auth.reviewVerification(user.id, approved) }
    }

    private fun changeProfile(action: suspend () -> PerfilCuenta) {
        viewModelScope.launch {
            try {
                val updated = action()
                mutableState.value = mutableState.value.copy(usuario = updated, error = null)
            } catch (e: ExpectedFailure) {
                mutableState.value = mutableState.value.copy(error = e.message)
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(error = "No se pudo actualizar el perfil.")
            }
        }
    }

    fun setEventQuery(query: String) { mutableState.value = mutableState.value.copy(eventQuery = query) }
    fun setEventFilter(filter: String) { mutableState.value = mutableState.value.copy(eventFilter = filter) }

    fun canManage(event: Event, userId: String): Boolean {
        if (userId.isBlank()) return false
        if (event.creatorId == userId) return true
        val venue = events.state.value.establishments.firstOrNull { it.id == event.venueId } ?: return false
        return venue.access.any { it.userId == userId && it.active && (it.role == VenueRole.ADMIN || it.role == VenueRole.MANAGER) }
    }

    fun saveEvent(eventId: String) {
        val user = mutableState.value.usuario ?: return
        changeEvent { events.save(user.id, eventId) }
    }

    fun createEstablishment(name: String, location: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { events.createEstablishment(userId, name, location) }
    }

    fun publishMappedEvent(
        title: String,
        dateText: String,
        location: com.example.pulzy.model.UbicacionEvento,
        place: String,
        description: String,
        capacity: String,
        price: String,
        topic: String = "Comunidad"
    ): Boolean {
        val user = state.value.usuario ?: return false
        changeEvent {
            val time = runCatching { java.time.LocalDateTime.parse(dateText.trim().replace(' ', 'T')) }.getOrNull()
                ?: throw ExpectedFailure("Introduce fecha AAAA-MM-DD y hora HH:mm.")
            val cents = runCatching { price.removePrefix("Bs").trim().ifEmpty { "0" }.replace(',', '.').toBigDecimal().movePointRight(2).intValueExact() }.getOrNull()
                ?: throw ExpectedFailure("Introduce un precio válido.")
            events.createEvent(
                user.id, title, topic,
                java.util.Date.from(time.atZone(java.time.ZoneId.systemDefault()).toInstant()),
                place.ifBlank { location.direccionLegible },
                description, null,
                capacity.toIntOrNull() ?: throw ExpectedFailure("Introduce un cupo entero."),
                cents, location
            )
        }
        return state.value.error == null
    }

    fun setVenueAccess(establishmentId: String, userId: String, role: VenueRole, active: Boolean) {
        val actorId = mutableState.value.usuario?.id ?: return
        changeEvent { events.setAccess(actorId, establishmentId, userId, role, active) }
    }

    fun createEvent(
        title: String, topic: String, dateText: String, location: String,
        description: String, establishmentId: String?, capacityText: String, priceText: String
    ) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent {
            val format = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply { isLenient = false }
            val date = try { format.parse(dateText.trim()) } catch (_: Exception) { null }
                ?: throw ExpectedFailure("Usa fecha y hora con formato AAAA-MM-DD HH:MM.")
            val capacity = capacityText.toIntOrNull() ?: throw ExpectedFailure("Introduce un cupo entero válido.")
            val price = priceText.toIntOrNull() ?: throw ExpectedFailure("Introduce un precio entero en centavos.")
            events.createEvent(userId, title, topic, date, location, description, establishmentId, capacity, price)
        }
    }

    fun closeEvent(eventId: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { events.closeRegistration(userId, eventId) }
    }

    private fun changeEvent(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
                mutableState.value = mutableState.value.copy(error = null)
            } catch (e: ExpectedFailure) {
                mutableState.value = mutableState.value.copy(error = e.message)
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(error = "No se pudo completar la operación.")
            }
        }
    }

    fun clearError() { mutableState.value = mutableState.value.copy(error = null) }
}
