# PULZI

Aplicación Android en Kotlin y Jetpack Compose con autenticación mediante **Firebase Authentication**, datos de negocio en **Room y SQLite Cloud** y un identificador de sesión en **DataStore Preferences**. Firebase conserva las credenciales; DataStore no autentica al usuario.

## Arquitectura (MVVM y SOLID)

```text
Pantalla Compose <-- ViewModel por función (AndroidViewModel + StateFlow)
                 <-- Interfaces pequeñas de repositorio (ISP)
                 <-- Repositorios Room (suspend + Flow + transacciones)
                 <-- DAOs / PulziDatabase (SQLite) + SessionDataStore
```

- **ViewModels por función**:
  - `AppViewModel`: autenticación, perfil, verificación universitaria, establecimientos y eventos (`FirebaseAuthRepository`, `RoomEventRepository`).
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
- Solicitud de revisión universitaria. La app no permite aprobarla: requiere un administrador y validación del servidor. Solicitarla no comprueba la propiedad del correo.
- Establecimientos con accesos activos de administrador o gestor; eventos con fechas reales, cupos, precio, ubicación, clima, búsqueda y guardados.
- Planes, invitaciones de participantes, asistencia y reservas con control de cupos.
- Pagos simulados con referencias únicas (sin distinción de mayúsculas/minúsculas), confirmación o rechazo y comprobantes.
- Grupos, invitaciones, conexiones, chat entre conexiones aceptadas y momentos con comentarios.

## SQLite Cloud (migración progresiva)

`DatabaseContainer` inyecta adaptadores híbridos de usuario, evento, establecimiento y social en los repositorios existentes. Los DAO de Room permanecen disponibles para transacciones, pruebas y operaciones que no tienen endpoint. No se cambia el esquema local.

- Las lecturas usan primero Room. Si una cuenta falta, se importa desde Cloud junto con verificación y temas, sin descargar credenciales antiguas. Los Flow siguen observando Room; los favoritos tienen su propia consulta remota.
- La lista y el detalle de eventos se consultan en Cloud. Crear o actualizar eventos también escribe en Cloud; el catálogo de temas se consulta mediante `get_todos_temas`.
- El registro crea la cuenta en Firebase, guarda el perfil con el UID de Firebase en Cloud/Room y actualiza intereses. Solo después publica una sesión utilizable. Si falla la provisión, cierra la sesión y permite recuperarla con login; puede ser necesario completar los datos del perfil. No almacena contraseñas nuevas en Room/Cloud. Las escrituras de perfil e intereses aún no son una transacción conjunta del servidor.
- Crear/actualizar eventos, guardar/quitar favoritos, crear establecimientos/accesos y actualizar perfil, verificación e intereses usan ahora sus funciones Cloud además de la copia local. Las listas de establecimientos, momentos y comentarios se consultan en Cloud al suscribirse y se actualizan tras escrituras desde esta instancia de la app. Las demás operaciones siguen en Room.
- Los favoritos se refrescan tras guardar/quitar y cada 30 segundos mientras hay una suscripción. Los fallos transitorios conservan la última emisión y reintentan. No bloquean el login. El perfil se importa si falta en Room al restaurar sesión; no hay sincronización continua del perfil entre dispositivos.
- `insert_temas` está disponible en el adaptador; la carga inicial de temas continúa siendo local para no subir datos de demostración al servidor.

### Contrato HTTP pendiente de validar con las funciones desplegadas

La consulta proporcionada (`SELECT * FROM usuarios WHERE id = $id`) confirma el parámetro `id`. La integración asume **POST con JSON**: `{"id":"…"}` para búsquedas por ID y `{"correo":"…"}` para correo. Una respuesta real confirmó el envoltorio `data` y `metadata`; `data: []` se interpreta como ausencia de registros. Una respuesta real de `get_usuario_by_id` confirmó una fila de usuario con los nombres de columna de `UsuarioDto`. La respuesta de los INSERT aún no está confirmada. Las listas de temas y guardados aceptan cadenas o filas con `nombre`/`evento_id`.

Los INSERT envían columnas en snake_case; temas usa `{"temas":[{"id":"…","nombre":"…"}]}`. `hash` y `sal` se serializan como arrays de bytes con signo (-128 a 127), incluso en `registrar_usuario_completo`. El YAML deja sin definir su formato BLOB; debe confirmarse si la función espera esos arrays, Base64 o hexadecimal. También falta confirmar respuestas y autenticación; estas suposiciones están concentradas en `SqliteCloudApi`, DTO y `SqliteCloudDataSource`.

`SQLITE_CLOUD_TOKEN` en `local.properties` configura el parámetro de consulta `apikey` descrito en OpenAPI. Sin él no se añade la clave. El cliente no reutiliza la clave de LatLng ni registra cuerpos con credenciales. No colocar claves administrativas en el APK; esta opción solo corresponde a un token permitido para clientes.

Las funciones adicionales del YAML 1.1.0 están enumeradas en `CloudFunction` y disponibles mediante `SqliteCloudDataSource.execute`. El YAML revisado añadió actualizar usuario/verificación y listar momentos, comentarios y establecimientos. El YAML más reciente incluye `get_todos_temas` y las cinco operaciones atómicas solicitadas. La pantalla obtiene los guardados del perfil del usuario actual, que consulta Cloud, sin una consulta global de favoritos. Registro, creación de plan y grupo, aceptación de invitación y confirmación de pago ya invocan sus funciones atómicas, pero los repositorios aún actualizan Room como copia local y varias lecturas y escrituras siguen siendo locales. Por tanto, la app todavía no está migrada completamente. Para añadir más funciones: mapear su respuesta, implementar la operación en el repositorio y reemplazar la dependencia local correspondiente. Las pruebas con MockWebServer verifican el contrato asumido; no validan el servidor real.

## Autorización del servidor y cuentas anteriores: pendientes de despliegue

El cliente de SQLite Cloud aún usa `apikey`; **Firebase Auth no protege por sí solo estas funciones**. No se han enviado ID tokens a ese destino ni se ha verificado su backend. Antes de producción se necesita un endpoint controlado que verifique firma, audiencia, emisor, expiración y UID del token Firebase, derive del token el actor de cada operación y compruebe propiedad y roles para perfiles, reservas, pagos y social. Una clave compartida en la APK no sustituye estas comprobaciones. No incluir una clave administrativa en la aplicación.

La migración de cuentas antiguas debe ejecutarse en el servidor con prueba de propiedad de la identidad original, vinculación al UID Firebase y conservación transaccional de todas las referencias (reservas, pagos, planes, grupos, accesos, favoritos y mensajes). El cliente detecta un correo existente con otro ID y bloquea su sobrescritura. No convierte automáticamente una coincidencia de correo en permiso para apropiarse de una cuenta. Las cuentas antiguas no pueden entrar con su contraseña local hasta implementar esa migración.

`FirebaseAuthRepositoryTest` usa una frontera inyectable del SDK y un DAO falso para comprobar provisión, restauración, cancelación, recuperación y protección de cuentas antiguas. No reemplaza pruebas con Firebase Emulator ni valida funciones desplegadas.

## Verificación

- Compilación y pruebas unitarias locales:
  ```bash
  ./gradlew :app:assembleDebug :app:testDebugUnitTest
  ```
- Pruebas instrumentadas de Room (validaciones, transacciones, rollback, concurrencia, privacidad y persistencia tras cerrar/reabrir la base de datos; requiere emulador o dispositivo conectado):
  ```bash
  ./gradlew :app:connectedDebugAndroidTest
  ```
