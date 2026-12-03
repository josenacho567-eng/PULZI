# PULZI

Aplicación Android en Kotlin y Jetpack Compose. La lógica funciona sin backend ni base de datos: todos los repositorios guardan datos en memoria y se reinician al cerrar el proceso.

## Arquitectura

Pantalla Compose → `AppViewModel` → interfaces de repositorio → modelos. Las implementaciones actuales son `InMemoryAuthRepository`, `InMemoryEventRepository`, `InMemoryBookingRepository`, `InMemoryPaymentRepository` e `InMemorySocialRepository`. Las contraseñas se derivan con sal fuera del hilo principal; las cuentas desaparecen al reiniciar el proceso.

## Funciones

- Registro, ingreso, cierre de sesión y edición del perfil.
- Solicitud y revisión **simulada** de verificación universitaria. La aprobación local no comprueba el correo.
- Establecimientos con accesos activos de administrador o gestor; eventos con fechas reales, cupos, precio, búsqueda y guardados.
- Planes, invitaciones de participantes, asistencia y reservas. Los cupos se liberan al cancelar antes del evento.
- Pagos simulados, referencias únicas, confirmación o rechazo y comprobantes. La reserva pendiente de pago vence al comenzar el evento.
- Grupos, invitaciones, conexiones, chat entre conexiones aceptadas y momentos con comentarios.

Los IDs de usuario se muestran en Perfil para probar invitaciones, conexiones y acceso a establecimientos entre cuentas creadas durante la misma ejecución.

## Verificación

`./gradlew :app:assembleDebug :app:testDebugUnitTest` ejecuta la compilación y las pruebas locales. La prueba instrumentada requiere un dispositivo o emulador conectado.
