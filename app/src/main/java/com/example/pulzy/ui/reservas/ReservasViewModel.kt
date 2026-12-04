package com.example.pulzy.ui.reservas

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.PlanRepository
import com.example.pulzy.data.ReservationRepository
import com.example.pulzy.data.local.SessionDataStore
import com.example.pulzy.di.DatabaseContainer
import com.example.pulzy.model.PlanSalida
import com.example.pulzy.model.Reservation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReservasUiState(
    val planes: List<PlanSalida> = emptyList(),
    val reservas: List<Reservation> = emptyList(),
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReservasViewModel @JvmOverloads constructor(
    application: Application,
    private val planRepository: PlanRepository = DatabaseContainer.bookingRepository(application),
    private val reservationRepository: ReservationRepository =
        (planRepository as? ReservationRepository) ?: DatabaseContainer.bookingRepository(application),
    private val sessionDataStore: SessionDataStore = DatabaseContainer.sessionDataStore(application)
) : AndroidViewModel(application) {

    private val _error = MutableStateFlow<String?>(null)

    private val datosUsuario: Flow<Pair<List<PlanSalida>, List<Reservation>>> =
        sessionDataStore.currentUserId.flatMapLatest { userId ->
            _error.value = null
            if (userId.isNullOrBlank()) {
                flowOf(emptyList<PlanSalida>() to emptyList())
            } else {
                combine(
                    planRepository.observarPlanesDelUsuario(userId),
                    reservationRepository.observarReservasDelUsuario(userId)
                ) { planes, reservas ->
                    planes to reservas
                }
            }
        }

    val uiState: StateFlow<ReservasUiState> = combine(
        datosUsuario,
        _error
    ) { (planes, reservas), error ->
        ReservasUiState(
            planes = planes,
            reservas = reservas,
            error = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReservasUiState()
    )

    fun crearPlan(eventId: String, title: String) {
        ejecutar { userId ->
            planRepository.createPlan(userId, eventId, title)
        }
    }

    fun agregarParticipante(planId: String, userId: String) {
        ejecutar { actorId ->
            planRepository.addParticipant(actorId, planId, userId)
        }
    }

    fun responderPlan(planId: String, attending: Boolean) {
        ejecutar { userId ->
            planRepository.respond(userId, planId, attending)
        }
    }

    fun reservar(planId: String) {
        ejecutar { userId ->
            reservationRepository.reserve(userId, planId)
        }
    }

    fun cancelarReserva(reservationId: String) {
        ejecutar { userId ->
            reservationRepository.cancel(userId, reservationId)
        }
    }

    fun limpiarError() {
        _error.value = null
    }

    private fun ejecutar(accion: suspend (userId: String) -> Unit) {
        viewModelScope.launch {
            val userId = sessionDataStore.currentUserId.first()
            if (userId.isNullOrBlank()) return@launch
            try {
                accion(userId)
                _error.value = null
            } catch (e: ExpectedFailure) {
                _error.value = e.message
            } catch (_: Exception) {
                _error.value = "No se pudo completar la operación."
            }
        }
    }
}
