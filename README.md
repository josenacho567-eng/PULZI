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

## SQLite Cloud (migración progresiva)

`DatabaseContainer` inyecta adaptadores híbridos de usuario, evento, establecimiento y social en los repositorios existentes. Los DAO de Room permanecen disponibles para transacciones, pruebas y operaciones que no tienen endpoint. No se cambia el esquema local.

- Las lecturas usan primero Room. Si una cuenta falta, se importa desde Cloud junto con credencial, verificación, temas y guardados; las escrituras locales de esa importación son una transacción. Los Flow siguen observando Room.
- La lista y el detalle de eventos se consultan en Cloud. Crear o actualizar eventos también escribe en Cloud; el catálogo de temas se consulta mediante `get_todos_temas`.
- El registro llama en orden a `insert_usuario`, `insert_credencial` e `insert_usuario_temas`; después actualiza la copia local y guarda la sesión en DataStore. Las tres escrituras Cloud no son una transacción conjunta: un fallo intermedio puede dejar una cuenta incompleta y requerir reparación en Cloud.
- Crear/actualizar eventos, guardar/quitar favoritos, crear establecimientos/accesos y actualizar perfil, verificación e intereses usan ahora sus funciones Cloud además de la copia local. Las listas de establecimientos, momentos y comentarios se consultan en Cloud al suscribirse y se actualizan tras escrituras desde esta instancia de la app. Las demás operaciones siguen en Room.
- La lista de favoritos del usuario actual se consulta en Cloud y se refresca después de guardar o quitar un evento en esta instancia. El perfil y otros datos aún usan Room; no hay sincronización automática de cambios hechos por otro dispositivo.
- `insert_temas` está disponible en el adaptador; la carga inicial de temas continúa siendo local para no subir datos de demostración al servidor.

### Contrato HTTP pendiente de validar con las funciones desplegadas

La consulta proporcionada (`SELECT * FROM usuarios WHERE id = $id`) confirma el parámetro `id`. La integración asume **POST con JSON**: `{"id":"…"}` para búsquedas por ID y `{"correo":"…"}` para correo. Una respuesta real confirmó el envoltorio `data` y `metadata`; `data: []` se interpreta como ausencia de registros. Una respuesta real de `get_usuario_by_id` confirmó una fila de usuario con los nombres de columna de `UsuarioDto`. La respuesta de los INSERT aún no está confirmada. Las listas de temas y guardados aceptan cadenas o filas con `nombre`/`evento_id`.

Los INSERT envían columnas en snake_case; temas usa `{"temas":[{"id":"…","nombre":"…"}]}`. `hash` y `sal` se serializan como arrays de bytes con signo (-128 a 127), incluso en `registrar_usuario_completo`. El YAML deja sin definir su formato BLOB; debe confirmarse si la función espera esos arrays, Base64 o hexadecimal. También falta confirmar respuestas y autenticación; estas suposiciones están concentradas en `SqliteCloudApi`, DTO y `SqliteCloudDataSource`.

`SQLITE_CLOUD_TOKEN` en `local.properties` configura el parámetro de consulta `apikey` descrito en OpenAPI. Sin él no se añade la clave. El cliente no reutiliza la clave de LatLng ni registra cuerpos con credenciales. No colocar claves administrativas en el APK; esta opción solo corresponde a un token permitido para clientes.

Las funciones adicionales del YAML 1.1.0 están enumeradas en `CloudFunction` y disponibles mediante `SqliteCloudDataSource.execute`. El YAML revisado añadió actualizar usuario/verificación y listar momentos, comentarios y establecimientos. El YAML más reciente incluye `get_todos_temas` y las cinco operaciones atómicas solicitadas. La pantalla obtiene los guardados del perfil del usuario actual, que consulta Cloud, sin una consulta global de favoritos. Registro, creación de plan y grupo, aceptación de invitación y confirmación de pago ya invocan sus funciones atómicas, pero los repositorios aún actualizan Room como copia local y varias lecturas y escrituras siguen siendo locales. Por tanto, la app todavía no está migrada completamente. Para añadir más funciones: mapear su respuesta, implementar la operación en el repositorio y reemplazar la dependencia local correspondiente. Las pruebas con MockWebServer verifican el contrato asumido; no validan el servidor real.

## Verificación

- Compilación y pruebas unitarias locales:
  ```bash
  ./gradlew :app:assembleDebug :app:testDebugUnitTest
  ```
- Pruebas instrumentadas de Room (validaciones, transacciones, rollback, concurrencia, privacidad y persistencia tras cerrar/reabrir la base de datos; requiere emulador o dispositivo conectado):
  ```bash
  ./gradlew :app:connectedDebugAndroidTest
  ```
