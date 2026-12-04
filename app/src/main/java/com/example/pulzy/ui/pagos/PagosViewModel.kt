package com.example.pulzy.ui.pagos

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.PaymentCommandRepository
import com.example.pulzy.data.PaymentQueryRepository
import com.example.pulzy.data.local.SessionDataStore
import com.example.pulzy.di.DatabaseContainer
import com.example.pulzy.model.Payment
import com.example.pulzy.model.PaymentReceipt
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

data class PagosUiState(
    val pagos: List<Payment> = emptyList(),
    val comprobantes: List<PaymentReceipt> = emptyList(),
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class PagosViewModel @JvmOverloads constructor(
    application: Application,
    private val paymentQueryRepository: PaymentQueryRepository = DatabaseContainer.paymentRepository(application),
    private val paymentCommandRepository: PaymentCommandRepository =
        (paymentQueryRepository as? PaymentCommandRepository) ?: DatabaseContainer.paymentRepository(application),
    private val sessionDataStore: SessionDataStore = DatabaseContainer.sessionDataStore(application)
) : AndroidViewModel(application) {

    private val _error = MutableStateFlow<String?>(null)

    private val datosUsuario: Flow<Pair<List<Payment>, List<PaymentReceipt>>> =
        sessionDataStore.currentUserId.flatMapLatest { userId ->
            _error.value = null
            if (userId.isNullOrBlank()) {
                flowOf(emptyList<Payment>() to emptyList())
            } else {
                combine(
                    paymentQueryRepository.observarPagosDelUsuario(userId),
                    paymentQueryRepository.observarComprobantesDelUsuario(userId)
                ) { pagos, comprobantes ->
                    pagos to comprobantes
                }
            }
        }

    val uiState: StateFlow<PagosUiState> = combine(
        datosUsuario,
        _error
    ) { (pagos, comprobantes), error ->
        PagosUiState(
            pagos = pagos,
            comprobantes = comprobantes,
            error = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PagosUiState()
    )

    fun registrarPago(reservationId: String, reference: String, amountText: String) {
        ejecutar { userId ->
            val amount = amountText.trim().toIntOrNull()
                ?: throw ExpectedFailure("Introduce un importe entero en centavos.")
            paymentCommandRepository.register(userId, reservationId, reference, amount)
        }
    }

    fun confirmarPago(paymentId: String) {
        ejecutar { userId ->
            paymentCommandRepository.confirm(userId, paymentId)
        }
    }

    fun rechazarPago(paymentId: String) {
        ejecutar { userId ->
            paymentCommandRepository.reject(userId, paymentId)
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
