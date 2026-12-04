package com.example.pulzy.data.local.mappers

import com.example.pulzy.data.local.entities.AccesoEstablecimientoEntity
import com.example.pulzy.data.local.entities.ComentarioEntity
import com.example.pulzy.data.local.entities.ComprobanteEntity
import com.example.pulzy.data.local.entities.ConexionEntity
import com.example.pulzy.data.local.entities.EstablecimientoEntity
import com.example.pulzy.data.local.entities.EventoEntity
import com.example.pulzy.data.local.entities.GrupoConMiembros
import com.example.pulzy.data.local.entities.GrupoEntity
import com.example.pulzy.data.local.entities.InvitacionGrupoEntity
import com.example.pulzy.data.local.entities.MensajeEntity
import com.example.pulzy.data.local.entities.MomentoEntity
import com.example.pulzy.data.local.entities.PagoEntity
import com.example.pulzy.data.local.entities.PlanConParticipantes
import com.example.pulzy.data.local.entities.PlanEntity
import com.example.pulzy.data.local.entities.ReservaConParticipantes
import com.example.pulzy.data.local.entities.ReservaEntity
import com.example.pulzy.data.local.entities.UsuarioEntity
import com.example.pulzy.model.Attendance
import com.example.pulzy.model.ChatMessage
import com.example.pulzy.model.Connection
import com.example.pulzy.model.Establishment
import com.example.pulzy.model.Event
import com.example.pulzy.model.GroupInvite
import com.example.pulzy.model.Moment
import com.example.pulzy.model.MomentComment
import com.example.pulzy.model.Payment
import com.example.pulzy.model.PaymentReceipt
import com.example.pulzy.model.PerfilCuenta
import com.example.pulzy.model.PlanSalida
import com.example.pulzy.model.Reservation
import com.example.pulzy.model.SocialGroup
import com.example.pulzy.model.UbicacionEvento
import com.example.pulzy.model.VenueAccess
import com.example.pulzy.model.VerificationStatus
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

fun UsuarioEntity.toDomain(
    verificacionStatus: VerificationStatus = VerificationStatus.NONE,
    temas: Set<String> = emptySet(),
    eventosGuardados: Set<String> = emptySet()
): PerfilCuenta {
    return PerfilCuenta(
        id = id,
        correo = correo,
        nombre = nombre,
        universidad = universidad,
        fotoUri = fotoUri,
        correoUniversitario = correoUniversitario,
        verificacion = verificacionStatus,
        temas = temas,
        eventosGuardados = eventosGuardados
    )
}

fun PerfilCuenta.toEntity(): UsuarioEntity {
    return UsuarioEntity(
        id = id,
        correo = correo,
        nombre = nombre,
        universidad = universidad,
        fotoUri = fotoUri,
        correoUniversitario = correoUniversitario
    )
}

fun EstablecimientoEntity.toDomain(accessList: List<VenueAccess> = emptyList()): Establishment {
    return Establishment(
        id = id,
        name = nombre,
        location = ubicacion,
        creatorId = creadorId,
        access = accessList
    )
}

fun Establishment.toEntity(): EstablecimientoEntity {
    return EstablecimientoEntity(
        id = id,
        nombre = name,
        ubicacion = location,
        creadorId = creatorId
    )
}

fun AccesoEstablecimientoEntity.toDomain(): VenueAccess {
    return VenueAccess(
        id = id,
        userId = usuarioId,
        role = rol,
        active = activo
    )
}

fun VenueAccess.toEntity(establecimientoId: String): AccesoEstablecimientoEntity {
    return AccesoEstablecimientoEntity(
        id = id,
        establecimientoId = establecimientoId,
        usuarioId = userId,
        rol = role,
        activo = active
    )
}

fun EventoEntity.toDomain(topicName: String = "Comunidad"): Event {
    val instant = Instant.ofEpochMilli(fechaMillis)
    val localDateTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault())
    val formatter = DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.forLanguageTag("es-BO"))
    val fechaFormateada = formatter.format(localDateTime)

    val ubicacionObj = if (latitud != null && longitud != null) {
        UbicacionEvento(
            latitud = latitud,
            longitud = longitud,
            direccionLegible = direccionLegible ?: lugar
        )
    } else null

    return Event(
        id = id,
        title = titulo,
        topic = topicName,
        date = fechaFormateada,
        location = lugar,
        description = descripcion,
        organizer = organizador,
        isFree = precioCentavos == 0,
        ubicacion = ubicacionObj,
        fechaHora = localDateTime,
        esAlAireLibre = alAireLibre,
        venueId = establecimientoId,
        creatorId = creadorId ?: "",
        capacity = cupo,
        priceCents = precioCentavos,
        registrationClosed = inscripcionCerrada
    )
}

fun Event.toEntity(temaId: String? = null): EventoEntity {
    val millis = fechaHora?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli()
        ?: System.currentTimeMillis()

    return EventoEntity(
        id = id,
        titulo = title,
        temaId = temaId,
        creadorId = creatorId.ifBlank { null },
        establecimientoId = venueId,
        organizador = organizer,
        fechaMillis = millis,
        lugar = location,
        descripcion = description,
        latitud = ubicacion?.latitud,
        longitud = ubicacion?.longitud,
        direccionLegible = ubicacion?.direccionLegible,
        alAireLibre = esAlAireLibre,
        cupo = capacity,
        precioCentavos = priceCents,
        inscripcionCerrada = registrationClosed
    )
}

fun PlanEntity.toDomain(participantesMap: Map<String, Attendance>): PlanSalida {
    return PlanSalida(
        id = id,
        creatorId = creadorId,
        eventId = eventoId,
        title = titulo,
        participants = participantesMap
    )
}

fun PlanSalida.toEntity(): PlanEntity {
    return PlanEntity(
        id = id,
        creadorId = creatorId,
        eventoId = eventId,
        titulo = title
    )
}

fun ReservaEntity.toDomain(participantIds: Set<String>): Reservation {
    return Reservation(
        id = id,
        planId = planId,
        eventId = eventoId,
        participantIds = participantIds,
        totalCents = totalCentavos,
        paidCents = pagadoCentavos,
        expiresAt = Date(expiraEnMillis),
        status = estado
    )
}

fun Reservation.toEntity(): ReservaEntity {
    return ReservaEntity(
        id = id,
        planId = planId,
        eventoId = eventId,
        totalCentavos = totalCents,
        pagadoCentavos = paidCents,
        expiraEnMillis = expiresAt.time,
        estado = status
    )
}

fun PagoEntity.toDomain(): Payment {
    return Payment(
        id = id,
        reservationId = reservaId,
        payerId = pagadorId,
        reference = referencia,
        amountCents = montoCentavos,
        status = estado
    )
}

fun Payment.toEntity(): PagoEntity {
    return PagoEntity(
        id = id,
        reservaId = reservationId,
        pagadorId = payerId,
        referencia = reference,
        montoCentavos = amountCents,
        estado = status
    )
}

fun ComprobanteEntity.toDomain(): PaymentReceipt {
    return PaymentReceipt(
        id = id,
        paymentId = pagoId,
        reservationId = reservaId,
        reference = referencia,
        amountCents = montoCentavos,
        issuedAt = Date(emitidoEnMillis)
    )
}

fun PaymentReceipt.toEntity(): ComprobanteEntity {
    return ComprobanteEntity(
        id = id,
        pagoId = paymentId,
        reservaId = reservationId,
        referencia = reference,
        montoCentavos = amountCents,
        emitidoEnMillis = issuedAt.time
    )
}

fun GrupoEntity.toDomain(memberIds: Set<String>): SocialGroup {
    return SocialGroup(
        id = id,
        name = nombre,
        creatorId = creadorId,
        memberIds = memberIds
    )
}

fun SocialGroup.toEntity(): GrupoEntity {
    return GrupoEntity(
        id = id,
        nombre = name,
        creadorId = creatorId
    )
}

fun InvitacionGrupoEntity.toDomain(): GroupInvite {
    return GroupInvite(
        id = id,
        groupId = grupoId,
        recipientId = destinatarioId,
        status = estado
    )
}

fun GroupInvite.toEntity(): InvitacionGrupoEntity {
    return InvitacionGrupoEntity(
        id = id,
        grupoId = groupId,
        destinatarioId = recipientId,
        estado = status
    )
}

fun ConexionEntity.toDomain(): Connection {
    return Connection(
        id = id,
        requesterId = solicitanteId,
        recipientId = destinatarioId,
        status = estado
    )
}

fun Connection.toEntity(): ConexionEntity {
    return ConexionEntity(
        id = id,
        solicitanteId = requesterId,
        destinatarioId = recipientId,
        estado = status
    )
}

fun MensajeEntity.toDomain(): ChatMessage {
    return ChatMessage(
        id = id,
        connectionId = conexionId,
        senderId = emisorId,
        text = texto,
        sentAt = Date(enviadoEnMillis)
    )
}

fun ChatMessage.toEntity(): MensajeEntity {
    return MensajeEntity(
        id = id,
        conexionId = connectionId,
        emisorId = senderId,
        texto = text,
        enviadoEnMillis = sentAt.time
    )
}

fun MomentoEntity.toDomain(): Moment {
    return Moment(
        id = id,
        authorId = autorId,
        text = texto,
        createdAt = Date(creadoEnMillis)
    )
}

fun Moment.toEntity(): MomentoEntity {
    return MomentoEntity(
        id = id,
        autorId = authorId,
        texto = text,
        creadoEnMillis = createdAt.time
    )
}

fun ComentarioEntity.toDomain(): MomentComment {
    return MomentComment(
        id = id,
        momentId = momentoId,
        authorId = autorId,
        text = texto,
        createdAt = Date(creadoEnMillis)
    )
}

fun MomentComment.toEntity(): ComentarioEntity {
    return ComentarioEntity(
        id = id,
        momentoId = momentId,
        autorId = authorId,
        texto = text,
        creadoEnMillis = createdAt.time
    )
}

fun PlanConParticipantes.toDomain(): PlanSalida {
    return plan.toDomain(
        participantesMap = participantes.associate { it.usuarioId to it.asistencia }
    )
}

fun ReservaConParticipantes.toDomain(): Reservation {
    return reserva.toDomain(
        participantIds = participantes.map { it.usuarioId }.toSet()
    )
}

fun GrupoConMiembros.toDomain(): SocialGroup {
    return grupo.toDomain(
        memberIds = miembros.map { it.usuarioId }.toSet()
    )
}
