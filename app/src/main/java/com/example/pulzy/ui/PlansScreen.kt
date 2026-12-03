package com.example.pulzy.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pulzy.model.Attendance
import com.example.pulzy.model.Event
import com.example.pulzy.model.Plan
import com.example.pulzy.model.Reservation
import com.example.pulzy.model.ReservationStatus
import com.example.pulzy.ui.theme.*

@Composable
fun PlansScreen(
    userId: String,
    events: List<Event>,
    plans: List<Plan>,
    reservations: List<Reservation>,
    onCreatePlan: (String, String) -> Unit,
    onAddParticipant: (String, String) -> Unit,
    onRespond: (String, Boolean) -> Unit,
    onReserve: (String) -> Unit,
    onCancel: (String) -> Unit,
    error: String?,
    modifier: Modifier = Modifier
) {
    var title by remember { mutableStateOf("") }
    var selectedEventId by remember { mutableStateOf(events.firstOrNull()?.id) }
    var participantId by remember { mutableStateOf("") }
    Page(modifier) {
        Heading("Tus planes", "Organiza una salida, confirma asistencia y reserva cupos.")
        Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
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
        plans.filter { userId in it.participants }.forEach { plan ->
            val event = events.firstOrNull { it.id == plan.eventId }
            val reservation = reservations.lastOrNull { it.planId == plan.id && it.status != ReservationStatus.CANCELED }
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(plan.title, fontWeight = FontWeight.Bold, color = Ink)
                    Text(event?.title ?: "Evento eliminado", color = Violet)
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
                            TextButton(onClick = { onCancel(reservation.id) }) { Text("Cancelar reserva") }
                        }
                    }
                }
            }
        }
    }
}
