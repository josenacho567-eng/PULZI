package com.example.pulzy.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pulzy.model.Attendance
import com.example.pulzy.model.Event
import com.example.pulzy.model.PlanSalida
import com.example.pulzy.model.Reservation
import com.example.pulzy.model.ReservationStatus
import com.example.pulzy.model.Payment
import com.example.pulzy.model.PaymentReceipt
import com.example.pulzy.model.PaymentStatus
import com.example.pulzy.ui.theme.*

@Composable
fun PlansScreen(
    userId: String,
    events: List<Event>,
    plans: List<PlanSalida>,
    reservations: List<Reservation>,
    payments: List<Payment>,
    receipts: List<PaymentReceipt>,
    onRegisterPayment: (String, String, String) -> Unit,
    onConfirmPayment: (String) -> Unit,
    onRejectPayment: (String) -> Unit,
    onCreatePlan: (String, String) -> Unit,
    onAddParticipant: (String, String) -> Unit,
    onRespond: (String, Boolean) -> Unit,
    onReserve: (String) -> Unit,
    onCancel: (String) -> Unit,
    error: String?,
    modifier: Modifier = Modifier
) {
    var title by rememberSaveable { mutableStateOf("") }
    var selectedEventId by rememberSaveable { mutableStateOf(events.firstOrNull()?.id) }
    Page(modifier) {
        var creating by rememberSaveable { mutableStateOf(false) }
        PulziTopBar(title = "Mis planes", action = {
            TextButton(onClick = { creating = !creating }) { Text(if (creating) "Cerrar" else "Crear plan") }
        })
        if (creating) Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Crear plan", fontWeight = FontWeight.Bold, color = Ink)
                PulziField(title, { title = it }, "Nombre del plan")
                Text("Selecciona el evento", color = Ink)
                events.forEach { event ->
                    FilterChip(selectedEventId == event.id, { selectedEventId = event.id },
                        label = { Text(event.title) })
                }
                PulziButton("Crear plan", { selectedEventId?.let { onCreatePlan(it, title) } })
            }
        }
        if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
        if (plans.none { userId in it.participants } && !creating) {
            Text("Aún no tienes planes. Crea uno para invitar a tu grupo.", color = Muted)
        }
        plans.filter { userId in it.participants }.forEach { plan ->
            key(plan.id) {
                var participantId by rememberSaveable { mutableStateOf("") }
                var paymentReference by rememberSaveable { mutableStateOf("") }
                var paymentAmount by rememberSaveable { mutableStateOf("") }
                val event = events.firstOrNull { it.id == plan.eventId }
                val reservation = reservations.lastOrNull { it.planId == plan.id && it.status != ReservationStatus.CANCELED }
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(plan.title, fontWeight = FontWeight.Bold, color = Ink)
                        Text(event?.title ?: "Evento eliminado", color = Violet)
                        event?.let { Text("${it.date} · ${it.location}", color = Muted) }
                        PulziStatusPill("${plan.participants.values.count { it == Attendance.CONFIRMED }} confirmados", StatusTone.Green)
                        plan.participants.forEach { (id, status) ->
                            Text("${id.take(8)}…: ${when (status) {
                                Attendance.INVITED -> "Invitado"
                                Attendance.CONFIRMED -> "Asistirá"
                                Attendance.DECLINED -> "No asistirá"
                            }}", color = Ink)
                        }
                        if (plan.participants[userId] == Attendance.INVITED) {
                            Row {
                                TextButton(onClick = { onRespond(plan.id, true) }) { Text("Confirmar asistencia") }
                                TextButton(onClick = { onRespond(plan.id, false) }) { Text("No asistiré") }
                            }
                        }
                        if (plan.creatorId == userId) {
                            if (reservation == null) {
                                PulziField(participantId, { participantId = it }, "ID de participante")
                                TextButton(onClick = { onAddParticipant(plan.id, participantId) }) { Text("Invitar participante") }
                                PulziButton("Reservar", { onReserve(plan.id) })
                            } else {
                                Text("Reserva: ${if (reservation.status == ReservationStatus.CONFIRMED) "Confirmada" else "Pendiente de pago"}",
                                    color = Ink)
                                Text("Cupos: ${reservation.participantIds.size} · Total: Bs ${reservation.totalCents / 100.0}", color = Ink)
                                Text("Pagado: Bs ${reservation.paidCents / 100.0} · Pendiente: Bs ${(reservation.totalCents - reservation.paidCents) / 100.0}", color = Ink)
                                if (reservation.status == ReservationStatus.PENDING) {
                                    PulziField(paymentReference, { paymentReference = it }, "Referencia de pago")
                                    PulziField(paymentAmount, { paymentAmount = it }, "Importe en centavos")
                                    PulziButton("Registrar pago simulado", {
                                        onRegisterPayment(reservation.id, paymentReference, paymentAmount)
                                    })
                                }
                                payments.filter { it.reservationId == reservation.id }.forEach { payment ->
                                    Text("Pago ${payment.reference}: ${when (payment.status) {
                                        PaymentStatus.REGISTERED -> "Registrado"
                                        PaymentStatus.CONFIRMED -> "Confirmado"
                                        PaymentStatus.REJECTED -> "Rechazado"
                                    }}", color = Ink)
                                    if (payment.status == PaymentStatus.REGISTERED) {
                                        Row {
                                            TextButton(onClick = { onConfirmPayment(payment.id) }) { Text("Confirmar") }
                                            TextButton(onClick = { onRejectPayment(payment.id) }) { Text("Rechazar") }
                                        }
                                    }
                                }
                                receipts.filter { it.reservationId == reservation.id }.forEach { receipt ->
                                    Text("Comprobante ${receipt.id.take(8)} · Ref. ${receipt.reference} · Bs ${receipt.amountCents / 100.0}",
                                        color = Violet)
                                }
                                TextButton(onClick = { onCancel(reservation.id) }) { Text("Cancelar reserva") }
                            }
                        }
                    }
                }
            }
        }
    }
}
