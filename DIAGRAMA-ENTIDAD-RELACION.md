# PULZI · Diagrama Entidad-Relación (Room / SQLite)

Base de datos local `PulziDatabase` (`pulzi_database.db`, versión 1, 22 tablas). Todas las entidades de cuentas, eventos, reservas, pagos y social se persisten en SQLite con integridad referencial (`ForeignKey`) e índices únicos.

```mermaid
erDiagram
    usuarios {
        TEXT id PK
        TEXT correo UK "NOCASE"
        TEXT nombre
        TEXT universidad
        TEXT foto_uri
        TEXT correo_universitario
    }

    credenciales {
        TEXT id PK
        TEXT usuario_id FK, UK "CASCADE"
        BLOB hash
        BLOB sal
        TEXT algoritmo
        INTEGER iteraciones
    }

    verificaciones {
        TEXT id PK
        TEXT usuario_id FK, UK "CASCADE"
        TEXT correo_universitario
        TEXT estado "NONE|PENDING|APPROVED|REJECTED"
    }

    temas {
        TEXT id PK
        TEXT nombre UK
    }

    usuario_temas {
        TEXT usuario_id PK, FK "CASCADE"
        TEXT tema_id PK, FK "CASCADE"
    }

    establecimientos {
        TEXT id PK
        TEXT nombre
        TEXT ubicacion
        TEXT creador_id FK "RESTRICT"
    }

    accesos_establecimiento {
        TEXT id PK
        TEXT establecimiento_id FK "CASCADE"
        TEXT usuario_id FK "CASCADE"
        TEXT rol "ADMIN|MANAGER"
        INTEGER activo
    }

    eventos {
        TEXT id PK
        TEXT titulo
        TEXT tema_id FK "SET_NULL"
        TEXT creador_id FK "SET_NULL"
        TEXT establecimiento_id FK "SET_NULL"
        TEXT organizador
        INTEGER fecha_millis
        TEXT lugar
        TEXT descripcion
        REAL latitud
        REAL longitud
        TEXT direccion_legible
        INTEGER al_aire_libre
        INTEGER cupo
        INTEGER precio_centavos
        INTEGER inscripcion_cerrada
    }

    eventos_guardados {
        TEXT usuario_id PK, FK "CASCADE"
        TEXT evento_id PK, FK "CASCADE"
    }

    planes {
        TEXT id PK
        TEXT creador_id FK "RESTRICT"
        TEXT evento_id FK "RESTRICT"
        TEXT titulo
    }

    plan_participantes {
        TEXT plan_id PK, FK "CASCADE"
        TEXT usuario_id PK, FK "RESTRICT"
        TEXT asistencia "INVITED|CONFIRMED|DECLINED"
    }

    reservas {
        TEXT id PK
        TEXT plan_id FK "RESTRICT"
        TEXT evento_id FK "RESTRICT"
        INTEGER total_centavos
        INTEGER pagado_centavos
        INTEGER expira_en_millis
        TEXT estado "PENDING|CONFIRMED|CANCELED"
    }

    reserva_participantes {
        TEXT reserva_id PK, FK "CASCADE"
        TEXT usuario_id PK, FK "RESTRICT"
    }

    pagos {
        TEXT id PK
        TEXT reserva_id FK "RESTRICT"
        TEXT pagador_id FK "RESTRICT"
        TEXT referencia UK "NOCASE"
        INTEGER monto_centavos
        TEXT estado "REGISTERED|CONFIRMED|REJECTED"
    }

    comprobantes {
        TEXT id PK
        TEXT pago_id FK, UK "RESTRICT"
        TEXT reserva_id FK "RESTRICT"
        TEXT referencia
        INTEGER monto_centavos
        INTEGER emitido_en_millis
    }

    grupos {
        TEXT id PK
        TEXT nombre
        TEXT creador_id FK "RESTRICT"
    }

    grupo_miembros {
        TEXT grupo_id PK, FK "CASCADE"
        TEXT usuario_id PK, FK "CASCADE"
    }

    invitaciones_grupo {
        TEXT id PK
        TEXT grupo_id FK "CASCADE"
        TEXT destinatario_id FK "CASCADE"
        TEXT estado "PENDING|ACCEPTED|DECLINED"
    }

    conexiones {
        TEXT id PK
        TEXT solicitante_id FK "CASCADE"
        TEXT destinatario_id FK "CASCADE"
        TEXT estado "PENDING|ACCEPTED|BLOCKED"
    }

    mensajes {
        TEXT id PK
        TEXT conexion_id FK "CASCADE"
        TEXT emisor_id FK "CASCADE"
        TEXT texto
        INTEGER enviado_en_millis
    }

    momentos {
        TEXT id PK
        TEXT autor_id FK "CASCADE"
        TEXT texto
        INTEGER creado_en_millis
    }

    comentarios {
        TEXT id PK
        TEXT momento_id FK "CASCADE"
        TEXT autor_id FK "CASCADE"
        TEXT texto
        INTEGER creado_en_millis
    }

    usuarios ||--o| credenciales : "tiene"
    usuarios ||--o| verificaciones : "solicita"
    usuarios ||--o{ usuario_temas : "prefiere"
    temas ||--o{ usuario_temas : "clasifica"

    usuarios ||--o{ establecimientos : "crea"
    establecimientos ||--o{ accesos_establecimiento : "otorga"
    usuarios ||--o{ accesos_establecimiento : "recibe"

    temas ||--o{ eventos : "categoriza"
    usuarios ||--o{ eventos : "organiza"
    establecimientos ||--o{ eventos : "aloja"
    usuarios ||--o{ eventos_guardados : "guarda"
    eventos ||--o{ eventos_guardados : "guardado_por"

    usuarios ||--o{ planes : "crea"
    eventos ||--o{ planes : "motiva"
    planes ||--o{ plan_participantes : "incluye"
    usuarios ||--o{ plan_participantes : "participa"

    planes ||--o{ reservas : "genera"
    eventos ||--o{ reservas : "asigna_cupos"
    reservas ||--o{ reserva_participantes : "ocupa"
    usuarios ||--o{ reserva_participantes : "asiste"

    reservas ||--o{ pagos : "recibe"
    usuarios ||--o{ pagos : "registra"
    pagos ||--o| comprobantes : "emite"
    reservas ||--o{ comprobantes : "respalda"

    usuarios ||--o{ grupos : "administra"
    grupos ||--o{ grupo_miembros : "integra"
    usuarios ||--o{ grupo_miembros : "pertenece"
    grupos ||--o{ invitaciones_grupo : "envia"
    usuarios ||--o{ invitaciones_grupo : "recibe"

    usuarios ||--o{ conexiones : "solicita"
    usuarios ||--o{ conexiones : "destinatario"
    conexiones ||--o{ mensajes : "contiene"
    usuarios ||--o{ mensajes : "envia"

    usuarios ||--o{ momentos : "publica"
    momentos ||--o{ comentarios : "recibe"
    usuarios ||--o{ comentarios : "escribe"
```

## Restricciones e invariantes clave

- **Unicidad en SQLite**:
  - `usuarios(correo)` único sin distinción de mayúsculas (`NOCASE`).
  - `credenciales(usuario_id)` y `verificaciones(usuario_id)` relación 1:1.
  - `accesos_establecimiento(establecimiento_id, usuario_id)` único por establecimiento y usuario.
  - `pagos(referencia)` único (`NOCASE`) y `comprobantes(pago_id)` relación 1:1.
  - `conexiones(solicitante_id, destinatario_id)` único (además el repositorio valida duplicados en ambos sentidos).
- **Operaciones transaccionales atómicas** (`PulziDatabase.ejecutarEnTransaccion`):
  - **Reservar** (`RoomBookingRepository.reserve`): comprueba inscripciones abiertas, fecha futura, participantes confirmados, inexistencia de otra reserva activa del plan, ausencia de participantes duplicados en otras reservas activas del mismo evento y cupos disponibles; inserta `reservas` + `reserva_participantes`.
  - **Cancelar** (`RoomBookingRepository.cancel`): valida permisos del creador y fecha futura; actualiza `reservas.estado = CANCELED` mediante `@Update`.
  - **Registrar y confirmar pago** (`RoomPaymentRepository.register` / `confirm`): controla el importe pendiente acumulado (`pagado_centavos + SUM(REGISTERED)`); al confirmar, actualiza `reservas`, actualiza `pagos` e inserta `comprobantes` atómicamente.
  - **Aceptar invitación** (`RoomSocialRepository.respondInvite` / `acceptConnection`): actualiza el estado de la invitación e inserta la membresía en `grupo_miembros` atómicamente.
- **Visibilidad por usuario**:
  - `BookingDao`: filtra `planes` y `reservas` por creador o participante.
  - `PaymentDao`: filtra `pagos` y `comprobantes` por `pagador_id`.
  - `SocialDao`: filtra `grupos` por `grupo_miembros.usuario_id`, `invitaciones_grupo` por `destinatario_id`, `conexiones` por `solicitante_id` / `destinatario_id` y `mensajes` mediante `INNER JOIN conexiones`.
