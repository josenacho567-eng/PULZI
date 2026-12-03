package com.example.pulzy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pulzy.data.AuthRepository
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.InMemoryAuthRepository
import com.example.pulzy.data.EventRepository
import com.example.pulzy.data.InMemoryEventRepository
import com.example.pulzy.data.BookingRepository
import com.example.pulzy.data.InMemoryBookingRepository
import com.example.pulzy.data.PaymentRepository
import com.example.pulzy.data.InMemoryPaymentRepository
import com.example.pulzy.data.SocialRepository
import com.example.pulzy.data.InMemorySocialRepository
import com.example.pulzy.model.SocialGroup
import com.example.pulzy.model.Connection
import com.example.pulzy.model.ChatMessage
import com.example.pulzy.model.GroupInvite
import com.example.pulzy.model.Event
import com.example.pulzy.model.VenueRole
import java.text.SimpleDateFormat
import java.util.Locale
import com.example.pulzy.model.PerfilCuenta
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AppUiState(val usuario: PerfilCuenta? = null, val busy: Boolean = false, val error: String? = null,
    val eventQuery: String = "", val eventFilter: String = "Todos")

class AppViewModel(
    private val auth: AuthRepository = InMemoryAuthRepository(),
    private val events: EventRepository = InMemoryEventRepository(),
    private val bookings: BookingRepository = InMemoryBookingRepository(events),
    private val payments: PaymentRepository = InMemoryPaymentRepository(bookings),
    private val social: SocialRepository = InMemorySocialRepository({ auth.findUserById(it) != null })
) : ViewModel() {
    val eventStore = events.state
    val bookingStore = bookings.state
    val paymentStore = payments.state
    val socialStore = social.state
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

    private fun changeProfile(action: () -> PerfilCuenta) {
        try {
            mutableState.value = mutableState.value.copy(usuario = action(), error = null)
        } catch (e: ExpectedFailure) {
            mutableState.value = mutableState.value.copy(error = e.message)
        } catch (e: Exception) {
            mutableState.value = mutableState.value.copy(error = "No se pudo actualizar el perfil.")
        }
    }

    fun setEventQuery(query: String) { mutableState.value = mutableState.value.copy(eventQuery = query) }
    fun setEventFilter(filter: String) { mutableState.value = mutableState.value.copy(eventFilter = filter) }
    fun searchEvents(query: String, filter: String, userId: String): List<Event> = events.search(query, filter, userId)
    fun recommendedEvents(topics: Set<String>): List<Event> = events.recommended(topics)
    fun canManage(event: Event, userId: String): Boolean = events.canManage(userId, event)

    fun saveEvent(eventId: String) {
        val user = mutableState.value.usuario ?: return
        changeEvent { events.save(user.id, eventId) }
    }

    fun createEstablishment(name: String, location: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { events.createEstablishment(userId, name, location) }
    }

    fun publishMappedEvent(title: String, dateText: String, location: com.example.pulzy.model.UbicacionEvento,
                           place: String, description: String, capacity: String, price: String): Boolean {
        val user = state.value.usuario ?: return false
        changeEvent {
            val time = runCatching { java.time.LocalDateTime.parse(dateText.trim().replace(' ', 'T')) }.getOrNull()
                ?: throw ExpectedFailure("Introduce fecha AAAA-MM-DD y hora HH:mm.")
            val cents = runCatching { price.removePrefix("Bs").trim().ifEmpty { "0" }.replace(',', '.').toBigDecimal().movePointRight(2).intValueExact() }.getOrNull()
                ?: throw ExpectedFailure("Introduce un precio válido.")
            events.createEvent(user.id, title, com.example.pulzy.model.DemoEvents.topics.first(),
                java.util.Date.from(time.atZone(java.time.ZoneId.systemDefault()).toInstant()), place.ifBlank { location.direccionLegible },
                description, null, capacity.toIntOrNull() ?: throw ExpectedFailure("Introduce un cupo entero."), cents, location)
        }
        return state.value.error == null
    }

    fun setVenueAccess(establishmentId: String, userId: String, role: VenueRole, active: Boolean) {
        val actorId = mutableState.value.usuario?.id ?: return
        changeEvent { events.setAccess(actorId, establishmentId, userId, role, active) }
    }

    fun createEvent(title: String, topic: String, dateText: String, location: String,
                    description: String, establishmentId: String?, capacityText: String, priceText: String) {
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

    fun createPlan(eventId: String, title: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { bookings.createPlan(userId, eventId, title) }
    }

    fun addParticipant(planId: String, userId: String) {
        val actorId = mutableState.value.usuario?.id ?: return
        changeEvent { bookings.addParticipant(actorId, planId, userId) }
    }

    fun respondToPlan(planId: String, attending: Boolean) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { bookings.respond(userId, planId, attending) }
    }

    fun reserve(planId: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { bookings.reserve(userId, planId) }
    }

    fun cancelReservation(reservationId: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { bookings.cancel(userId, reservationId) }
    }

    fun registerPayment(reservationId: String, reference: String, amountText: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent {
            val amount = amountText.toIntOrNull() ?: throw ExpectedFailure("Introduce un importe entero en centavos.")
            payments.register(userId, reservationId, reference, amount)
        }
    }

    fun confirmPayment(paymentId: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { payments.confirm(userId, paymentId) }
    }

    fun rejectPayment(paymentId: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { payments.reject(userId, paymentId) }
    }

    fun myGroups(userId: String): List<SocialGroup> = social.myGroups(userId)
    fun myInvitations(userId: String): List<GroupInvite> = social.myInvitations(userId)
    fun myConnections(userId: String): List<Connection> = social.myConnections(userId)
    fun conversation(userId: String, connectionId: String): List<ChatMessage> = social.conversation(userId, connectionId)

    fun createGroup(name: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { social.createGroup(userId, name) }
    }
    fun inviteToGroup(groupId: String, recipientId: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { social.invite(userId, groupId, recipientId) }
    }
    fun respondToInvite(inviteId: String, accept: Boolean) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { social.respondInvite(userId, inviteId, accept) }
    }
    fun requestConnection(recipientId: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { social.requestConnection(userId, recipientId) }
    }
    fun acceptConnection(connectionId: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { social.acceptConnection(userId, connectionId) }
    }
    fun blockConnection(connectionId: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { social.blockConnection(userId, connectionId) }
    }
    fun sendMessage(connectionId: String, text: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { social.sendMessage(userId, connectionId, text) }
    }
    fun postMoment(text: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { social.postMoment(userId, text) }
    }
    fun comment(momentId: String, text: String) {
        val userId = mutableState.value.usuario?.id ?: return
        changeEvent { social.comment(userId, momentId, text) }
    }

    private fun changeEvent(action: () -> Any) {
        try {
            action()
            mutableState.value = mutableState.value.copy(error = null)
        } catch (e: ExpectedFailure) {
            mutableState.value = mutableState.value.copy(error = e.message)
        } catch (e: Exception) {
            mutableState.value = mutableState.value.copy(error = "No se pudo completar la operación.")
        }
    }

    fun clearError() { mutableState.value = mutableState.value.copy(error = null) }
}
