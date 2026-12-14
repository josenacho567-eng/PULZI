package com.example.pulzy.data.remote

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonElement
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Url

/**
 * Contrato provisional: POST con JSON en snake_case. Confirmar con las funciones desplegadas.
 * Se concentra aquí para adaptar el transporte sin modificar Room ni los repositorios.
 */
interface SqliteCloudApi {
    @POST
    suspend fun execute(@Url path: String, @Body body: JsonObject): retrofit2.Response<JsonElement>
    @POST("get_usuario_by_id")
    suspend fun getUsuarioById(@Body params: JsonObject): JsonElement
    @POST("get_usuario_by_correo")
    suspend fun getUsuarioByCorreo(@Body params: JsonObject): JsonElement
    @POST("get_verificacion_by_usuario_id")
    suspend fun getVerificacion(@Body params: JsonObject): JsonElement
    @POST("get_credencial_by_usuario_id")
    suspend fun getCredencial(@Body params: JsonObject): JsonElement
    @POST("get_temas_by_usuario_id")
    suspend fun getTemas(@Body params: JsonObject): JsonElement
    @POST("get_evento_by_id")
    suspend fun getEvento(@Body params: JsonObject): JsonElement
    @POST("get_eventos_guardados_ids")
    suspend fun getGuardados(@Body params: JsonObject): JsonElement
    @POST("insert_usuario")
    suspend fun insertUsuario(@Body body: JsonObject): retrofit2.Response<JsonElement>
    @POST("insert_credencial")
    suspend fun insertCredencial(@Body body: JsonObject): retrofit2.Response<JsonElement>
    @POST("insert_verificacion")
    suspend fun insertVerificacion(@Body body: VerificacionDto): retrofit2.Response<JsonElement>
    @POST("insert_temas")
    suspend fun insertTemas(@Body body: JsonObject): retrofit2.Response<JsonElement>
}
