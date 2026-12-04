# PULZI

Aplicación Android en Kotlin y Jetpack Compose con persistencia local completa en **Room (SQLite)** y sesión persistida con **DataStore Preferences**. Ningún dato de negocio de la app vive en memoria: toda la información sobrevive al cierre y reinicio completo de la aplicación.

## Arquitectura (MVVM y SOLID)

```text
Pantalla Compose <-- ViewModel por función (AndroidViewModel + StateFlow)
                 <-- Interfaces pequeñas de repositorio (ISP)
                 <-- Repositorios Room (suspend + Flow + transacciones)
                 <-- DAOs / PulziDatabase (SQLite) + SessionDataStore
```

- **ViewModels por función**:
  - `AppViewModel`: autenticación, perfil, verificación universitaria, establecimientos y eventos (`RoomAuthRepository`, `RoomEventRepository`).
  - `ReservasViewModel`: planes de salida y reservas con cupos (`PlanRepository`, `ReservationRepository` → `RoomBookingRepository`).
  - `PagosViewModel`: pagos simulados y comprobantes (`PaymentQueryRepository`, `PaymentCommandRepository` → `RoomPaymentRepository`).
  - `SocialViewModel`: grupos, invitaciones, conexiones, chat y momentos (`GroupRepository`, `ConnectionChatRepository`, `MomentRepository` → `RoomSocialRepository`).
- **Contenedor de dependencias**: `DatabaseContainer` provee el singleton `PulziDatabase`, `SessionDataStore`, DAOs y repositorios Room.
- **Dos APIs en un repositorio de datos**: `CityInfoRepository` reúne `getWeather()` (Open-Meteo) y `getHolidaysByYear()` (Nager.Date). `CityInfoContainer` comparte una instancia de `CityInfoRepositoryImpl` entre Clima y Calendario. Los casos de uso conservan sus contratos pequeños (`WeatherRepository` y `HolidayRepository`).

## Persistencia, transacciones y privacidad

- **Base de datos**: `PulziDatabase` (`pulzi_database.db`, 22 entidades normalizadas). Ver [DIAGRAMA-ENTIDAD-RELACION.md](DIAGRAMA-ENTIDAD-RELACION.md) y [MODELO-DE-CLASES-ACTUALIZADO.md](MODELO-DE-CLASES-ACTUALIZADO.md).
- **Transacciones atómicas y concurrencia**:
  - `PulziDatabase.ejecutarEnTransaccion` combina exclusión mutua (`Mutex`) con `RoomDatabase.withTransaction`.
  - **Reservar**: valida estado del evento, cupos disponibles, participantes sin reserva duplicada y una sola reserva activa por plan, insertando reserva y participantes juntos.
  - **Cancelar**: valida permisos y vigencia del evento y actualiza el estado liberando cupos.
  - **Confirmar pago**: actualiza reserva (`pagado_centavos` y estado), actualiza pago a `CONFIRMED` y emite comprobante en una sola transacción. Si falla cualquier paso, se revierte todo.
  - **Aceptar invitaciones**: actualiza el estado de la invitación y registra la membresía del grupo atómicamente.
  - Dos intentos simultáneos no pueden superar el cupo disponible ni el importe pendiente.
- **Privacidad por usuario**: las consultas `Flow` de los DAOs filtran por el usuario autenticado para que cada cuenta solo vea sus propios planes, reservas, pagos, comprobantes, grupos, invitaciones, conexiones y mensajes.

## Funciones

- Registro, ingreso, cierre de sesión (con persistencia en `SessionDataStore`) y edición del perfil.
- Solicitud y revisión **simulada** de verificación universitaria.
- Establecimientos con accesos activos de administrador o gestor; eventos con fechas reales, cupos, precio, ubicación, clima, búsqueda y guardados.
- Planes, invitaciones de participantes, asistencia y reservas con control de cupos.
- Pagos simulados con referencias únicas (sin distinción de mayúsculas/minúsculas), confirmación o rechazo y comprobantes.
- Grupos, invitaciones, conexiones, chat entre conexiones aceptadas y momentos con comentarios.

## Verificación

- Compilación y pruebas unitarias locales:
  ```bash
  ./gradlew :app:assembleDebug :app:testDebugUnitTest
  ```
- Pruebas instrumentadas de Room (validaciones, transacciones, rollback, concurrencia, privacidad y persistencia tras cerrar/reabrir la base de datos; requiere emulador o dispositivo conectado):
  ```bash
  ./gradlew :app:connectedDebugAndroidTest
  ```
