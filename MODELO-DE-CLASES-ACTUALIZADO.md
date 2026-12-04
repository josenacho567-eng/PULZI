# PULZI · modelo actual

Todos los datos de negocio viven en **Room (`PulziDatabase`)** mediante repositorios desacoplados por interfaces pequeñas (SOLID) y sesión persistida en `SessionDataStore`. Para el esquema completo de las 22 tablas SQLite, claves foráneas e índices, consulta [DIAGRAMA-ENTIDAD-RELACION.md](DIAGRAMA-ENTIDAD-RELACION.md).

```mermaid
classDiagram
direction LR
class PerfilCuenta {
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
  +LocalDateTime? fechaHora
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
class PlanSalida {
  +String id
  +String creatorId
  +String eventId
  +String title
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
  +String payerId
  +String reference
  +Int amountCents
  +PaymentStatus status
}
class PaymentReceipt {
  +String id
  +String paymentId
  +String reservationId
  +String reference
  +Int amountCents
  +Date issuedAt
}
class SocialGroup {
  +String id
  +String name
  +String creatorId
  +Set~String~ memberIds
}
class Connection {
  +String id
  +String requesterId
  +String recipientId
  +ConnectionStatus status
}
Event --> Establishment
PlanSalida --> Event
Reservation --> PlanSalida
Payment --> Reservation
PaymentReceipt --> Payment
SocialGroup --> PerfilCuenta
Connection --> PerfilCuenta
```

## Capas MVVM y repositorios Room

| Dominio | Interfaces (SOLID) | Implementación Room | ViewModel |
| --- | --- | --- | --- |
| Cuentas y perfil | `AuthRepository`, `ProfileRepository` | `RoomAuthRepository` | `AppViewModel` |
| Eventos y locales | `EventRepository` | `RoomEventRepository` | `AppViewModel` |
| Planes y reservas | `PlanRepository`, `ReservationRepository`, `BookingRepository` | `RoomBookingRepository` | `ReservasViewModel` |
| Pagos y comprobantes | `PaymentQueryRepository`, `PaymentCommandRepository`, `PaymentRepository` | `RoomPaymentRepository` | `PagosViewModel` |
| Social | `GroupRepository`, `ConnectionChatRepository`, `MomentRepository`, `SocialRepository` | `RoomSocialRepository` | `SocialViewModel` |

Además existen `GroupInvite`, `ChatMessage`, `Moment`, `MomentComment` y `UbicacionEvento`, mapeados entre entidades Room (`data/local/entities`) y modelos de dominio (`model`) en `EntityMappers.kt`.
