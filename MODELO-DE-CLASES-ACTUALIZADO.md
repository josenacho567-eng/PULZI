# PULZI · modelo actual

Los datos viven en memoria mediante interfaces de repositorio. `Evento` es un alias de `Event`: hay una sola entidad de evento y su fecha es `java.util.Date`.

```mermaid
classDiagram
direction LR
class Usuario {
  +String id
  +String correo
  +String nombre
  +String universidad
  +String? fotoUri
  +Set~String~ temas
  +VerificationStatus verificacion
}
class Event {
  +String id
  +Date date
  +String title
  +String topic
  +String? venueId
  +String creatorId
  +Int capacity
  +Int priceCents
  +Boolean registrationClosed
}
class Establishment {
  +String id
  +String creatorId
  +List~VenueAccess~ access
}
class Plan {
  +String id
  +String creatorId
  +String eventId
  +Map~String,Attendance~ participants
}
class Reservation {
  +String id
  +String planId
  +String eventId
  +Set~String~ participantIds
  +Int totalCents
  +Int paidCents
  +Date expiresAt
  +ReservationStatus status
}
class Payment {
  +String id
  +String reservationId
  +String reference
  +Int amountCents
  +PaymentStatus status
}
class SocialGroup {
  +String id
  +Set~String~ memberIds
}
class Connection {
  +String id
  +ConnectionStatus status
}
Event --> Establishment
Plan --> Event
Reservation --> Plan
Payment --> Reservation
SocialGroup --> Usuario
Connection --> Usuario
```

Además existen `GroupInvite`, `ChatMessage`, `Moment`, `MomentComment` y `PaymentReceipt`, cada uno con ID propio. Las implementaciones de repositorio se pueden sustituir por Room sin mover las reglas a los Composables.
