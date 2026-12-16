package com.example.pulzy.data.remote

import com.example.pulzy.data.local.entities.*
import kotlinx.serialization.json.*
import retrofit2.HttpException
import retrofit2.Response

/** Toda interpretación del contrato HTTP queda fuera de Room y del dominio. */
class SqliteCloudDataSource(private val api: SqliteCloudApi = SqliteCloudClient.api) {
    private val json = SqliteCloudClient.json

    /** Llama solo funciones conocidas del contrato; el nombre nunca procede de entrada libre. */
    suspend fun execute(function: CloudFunction, body: JsonObject = buildJsonObject { }): JsonElement {
        val response = api.execute(function.path, body)
        if (!response.isSuccessful) throw HttpException(response)
        return payload(response.body() ?: JsonNull)
    }
    private fun params(key: String, value: String) = buildJsonObject { put(key, value) }

    // Cada método llama exactamente a una Edge Function.
    private fun chatParams(userId: String, connectionId: String) = buildJsonObject {
        put("usuario_id", userId)
        put("conexion_id", connectionId)
    }

    suspend fun solicitarConexion(id: String, userId: String, recipientId: String) {
        execute(CloudFunction.SOLICITAR_CONEXION, buildJsonObject {
            put("id", id)
            put("usuario_id", userId)
            put("destinatario_id", recipientId)
        })
    }

    suspend fun listarConexiones(userId: String) =
        execute(CloudFunction.LISTAR_CONEXIONES, params("usuario_id", userId)).jsonArray.map {
            json.decodeFromJsonElement<ConexionChatDto>(it).toDomain()
        }

    suspend fun obtenerConexion(userId: String, connectionId: String) =
        one<ConexionChatDto>(execute(CloudFunction.OBTENER_CONEXION,
            chatParams(userId, connectionId)))?.toDomain()

    suspend fun aceptarConexion(userId: String, connectionId: String) {
        execute(CloudFunction.ACEPTAR_CONEXION, chatParams(userId, connectionId))
    }

    suspend fun bloquearConexion(userId: String, connectionId: String) {
        execute(CloudFunction.BLOQUEAR_CONEXION, chatParams(userId, connectionId))
    }

    suspend fun enviarMensaje(id: String, userId: String, connectionId: String, text: String) {
        execute(CloudFunction.ENVIAR_MENSAJE, buildJsonObject {
            put("id", id)
            put("usuario_id", userId)
            put("conexion_id", connectionId)
            put("texto", text)
        })
    }

    suspend fun listarMensajesConexion(userId: String, connectionId: String) =
        execute(CloudFunction.LISTAR_MENSAJES_CONEXION,
            chatParams(userId, connectionId)).jsonArray.map {
            json.decodeFromJsonElement<MensajeChatDto>(it).toDomain()
        }

    suspend fun listarMensajesUsuario(userId: String) =
        execute(CloudFunction.LISTAR_MENSAJES_USUARIO, params("usuario_id", userId)).jsonArray.map {
            json.decodeFromJsonElement<MensajeChatDto>(it).toDomain()
        }

    internal fun payload(value: JsonElement): JsonElement {
        if (value is JsonObject) {
            for (key in listOf("error", "errors")) {
                val error = value[key]
                val failed = when (error) {
                    null, JsonNull -> false
                    is JsonArray -> error.isNotEmpty()
                    is JsonObject -> error.isNotEmpty()
                    is JsonPrimitive -> error.content.isNotBlank() && error.booleanOrNull != false
                }
                // No incluir cuerpos remotos: pueden contener datos personales o credenciales.
                check(!failed) { "SQLite Cloud devolvió un error." }
            }
            return value["data"]?.takeUnless { it == JsonNull }
                ?: value["rows"] ?: value["data"] ?: value
        }
        return value
    }
    private inline fun <reified T> one(value: JsonElement): T? {
        val data = payload(value)
        val row = if (data is JsonArray) data.singleOrNull()
            .also { require(data.size <= 1) { "Se esperaba como máximo una fila." } } else data
        return row?.takeUnless { it == JsonNull }?.let { json.decodeFromJsonElement<T>(it) }
    }
    private fun checked(response: Response<JsonElement>) {
        if (!response.isSuccessful) throw HttpException(response)
        response.body()?.let { payload(it) }
    }

    suspend fun usuario(id: String) = one<UsuarioDto>(api.getUsuarioById(params("id", id)))?.toEntity()
    suspend fun usuarioPorCorreo(correo: String) =
        one<UsuarioDto>(api.getUsuarioByCorreo(params("correo", correo)))?.toEntity()
    suspend fun credencial(id: String) =
        one<CredencialDto>(api.getCredencial(params("usuario_id", id)))?.toEntity()
    suspend fun verificacion(id: String) =
        one<VerificacionDto>(api.getVerificacion(params("usuario_id", id)))?.toEntity()
    suspend fun evento(id: String) = one<EventoDto>(api.getEvento(params("id", id)))?.toEntity()
    suspend fun eventos(): List<EventoEntity> =
        execute(CloudFunction.OBSERVE_EVENTOS).jsonArray.map {
            json.decodeFromJsonElement<EventoDto>(it).toEntity()
        }
    suspend fun temas(id: String): List<String> {
        val rows = payload(api.getTemas(params("usuario_id", id))).jsonArray
        return rows.map { if (it is JsonObject) it.getValue("nombre").jsonPrimitive.content else it.jsonPrimitive.content }
    }
    suspend fun guardados(id: String): List<String> {
        val rows = payload(api.getGuardados(params("usuario_id", id))).jsonArray
        return rows.map { if (it is JsonObject) it.getValue("evento_id").jsonPrimitive.content else it.jsonPrimitive.content }
    }
    suspend fun establecimiento(id: String): EstablecimientoEntity? =
        one<EstablecimientoDto>(execute(CloudFunction.GET_ESTABLECIMIENTO_BY_ID, params("id", id)))?.toEntity()
    suspend fun accesos(establecimientoId: String): List<AccesoEstablecimientoEntity> =
        payload(execute(CloudFunction.GET_ACCESOS_BY_ESTABLECIMIENTO_ID,
            params("establecimiento_id", establecimientoId))).jsonArray.map {
            json.decodeFromJsonElement<AccesoDto>(it).toEntity()
        }
    suspend fun insertEstablecimiento(value: EstablecimientoEntity) {
        execute(CloudFunction.INSERT_ESTABLECIMIENTO, json.encodeToJsonElement(value.toDto()).jsonObject)
    }
    suspend fun insertAcceso(value: AccesoEstablecimientoEntity) {
        execute(CloudFunction.INSERT_ACCESO, json.encodeToJsonElement(value.toDto()).jsonObject)
    }
    suspend fun insertEvento(value: EventoEntity) {
        execute(CloudFunction.INSERT_EVENTO, json.encodeToJsonElement(value.toDto()).jsonObject)
    }
    suspend fun updateEvento(value: EventoEntity) {
        execute(CloudFunction.UPDATE_EVENTO, json.encodeToJsonElement(value.toDto()).jsonObject)
    }
    suspend fun insertGuardado(value: EventoGuardadoEntity) {
        execute(CloudFunction.INSERT_EVENTO_GUARDADO, buildJsonObject {
            put("usuario_id", value.usuarioId)
            put("evento_id", value.eventoId)
        })
    }
    suspend fun deleteGuardado(usuarioId: String, eventoId: String) {
        execute(CloudFunction.DELETE_EVENTO_GUARDADO, buildJsonObject {
            put("usuario_id", usuarioId)
            put("evento_id", eventoId)
        })
    }
    suspend fun todosTemas(): List<TemaEntity> =
        execute(CloudFunction.GET_TODOS_TEMAS).jsonArray.map {
            json.decodeFromJsonElement<TemaDto>(it).toEntity()
        }

    suspend fun registrarUsuarioCompleto(
        usuario: UsuarioEntity,
        credencial: CredencialEntity,
        temas: Set<String>
    ) {
        require(credencial.usuarioId == usuario.id) { "La credencial debe pertenecer al usuario del registro." }
        insertUsuario(usuario)
        insertCredencial(credencial)
        execute(CloudFunction.INSERT_USUARIO_TEMAS, buildJsonObject {
            put("usuario_id", usuario.id)
            put("temas", json.encodeToJsonElement(temas.sorted()))
        })
    }

    suspend fun crearPlanConCreador(id: String, creadorId: String, eventoId: String, titulo: String, asistencia: String) {
        execute(CloudFunction.CREAR_PLAN_CON_CREADOR, buildJsonObject {
            put("id", id)
            put("creador_id", creadorId)
            put("evento_id", eventoId)
            put("titulo", titulo)
            put("asistencia", asistencia)
        })
    }

    suspend fun crearGrupoConCreador(id: String, nombre: String, creadorId: String) {
        execute(CloudFunction.CREAR_GRUPO_CON_CREADOR, buildJsonObject {
            put("id", id)
            put("nombre", nombre)
            put("creador_id", creadorId)
        })
    }

    suspend fun aceptarInvitacionGrupo(invitacionId: String, usuarioId: String) {
        execute(CloudFunction.ACEPTAR_INVITACION_GRUPO, buildJsonObject {
            put("invitacion_id", invitacionId)
            put("usuario_id", usuarioId)
        })
    }

    suspend fun confirmarPagoConComprobante(
        pagoId: String, reservaId: String, estadoReserva: String,
        comprobanteId: String, emitidoEnMillis: Long
    ) {
        execute(CloudFunction.CONFIRMAR_PAGO_CON_COMPROBANTE, buildJsonObject {
            put("pago_id", pagoId)
            put("reserva_id", reservaId)
            put("estado_reserva", estadoReserva)
            put("comprobante_id", comprobanteId)
            put("emitido_en_millis", emitidoEnMillis)
        })
    }

    suspend fun updateUsuario(value: UsuarioEntity) {
        execute(CloudFunction.UPDATE_USUARIO, json.encodeToJsonElement(value.toDto()).jsonObject)
    }
    suspend fun updateVerificacion(value: VerificacionEntity) {
        execute(CloudFunction.UPDATE_VERIFICACION, buildJsonObject {
            put("usuario_id", value.usuarioId)
            put("correo_universitario", value.correoUniversitario)
            put("estado", value.estado.name)
        })
    }
    suspend fun updateUsuarioTemas(usuarioId: String, nombres: Set<String>) {
        execute(CloudFunction.UPDATE_USUARIO_TEMAS, buildJsonObject {
            put("usuario_id", usuarioId)
            put("nombres_temas", json.encodeToJsonElement(nombres.sorted()))
        })
    }
    suspend fun establecimientos(): List<EstablecimientoEntity> =
        execute(CloudFunction.OBSERVE_ESTABLECIMIENTOS).jsonArray.map {
            json.decodeFromJsonElement<EstablecimientoDto>(it).toEntity()
        }
    suspend fun momentos(): List<MomentoEntity> =
        execute(CloudFunction.OBSERVE_MOMENTOS).jsonArray.map {
            json.decodeFromJsonElement<MomentoDto>(it).toEntity()
        }
    suspend fun comentarios(): List<ComentarioEntity> =
        execute(CloudFunction.OBSERVE_TODOS_COMENTARIOS).jsonArray.map {
            json.decodeFromJsonElement<ComentarioDto>(it).toEntity()
        }
    suspend fun comentariosDeMomento(momentoId: String): List<ComentarioEntity> =
        execute(CloudFunction.OBSERVE_COMENTARIOS_BY_MOMENTO_ID,
            params("momento_id", momentoId)).jsonArray.map {
            json.decodeFromJsonElement<ComentarioDto>(it).toEntity()
        }
    suspend fun accesosActivos(usuarioId: String): List<AccesoEstablecimientoEntity> =
        execute(CloudFunction.GET_ACCESOS_ACTIVOS_BY_USUARIO_ID,
            params("usuario_id", usuarioId)).jsonArray.map {
            json.decodeFromJsonElement<AccesoDto>(it).toEntity()
        }
    suspend fun insertMomento(value: MomentoEntity) {
        execute(CloudFunction.INSERT_MOMENTO_ABORT, json.encodeToJsonElement(value.toDto()).jsonObject)
    }
    suspend fun insertComentario(value: ComentarioEntity) {
        execute(CloudFunction.INSERT_COMENTARIO_ABORT, json.encodeToJsonElement(value.toDto()).jsonObject)
    }
    suspend fun momento(id: String): MomentoEntity? =
        one<MomentoDto>(execute(CloudFunction.GET_MOMENTO_BY_ID, params("id", id)))?.toEntity()
    // insert_usuario usa parámetros de función; no el DTO de lectura/update (que lleva "id").
    suspend fun insertUsuario(value: UsuarioEntity) = checked(api.insertUsuario(buildJsonObject {
        put("usuario_id", value.id)
        put("correo", value.correo)
        put("nombre", value.nombre)
        put("universidad", value.universidad)
        put("foto_uri", value.fotoUri)
        put("correo_universitario", value.correoUniversitario)
    }))
    suspend fun insertCredencial(value: CredencialEntity) = checked(api.insertCredencial(buildJsonObject {
        put("credencial_id", value.id)
        put("usuario_id", value.usuarioId)
        put("hash", json.encodeToJsonElement(value.hash))
        put("sal", json.encodeToJsonElement(value.sal))
        put("algoritmo", value.algoritmo)
        put("iteraciones", value.iteraciones)
    }))
    suspend fun insertVerificacion(value: VerificacionEntity) = checked(api.insertVerificacion(value.toDto()))
    suspend fun insertTemas(values: List<TemaEntity>) = checked(api.insertTemas(buildJsonObject {
        put("temas", json.encodeToJsonElement(values.map { it.toDto() }))
    }))
}
