package com.example.pulzy.data.remote

import com.example.pulzy.data.ExpectedFailure
import com.example.pulzy.data.repository.RemoteConnectionChatRepository
import com.example.pulzy.model.ConnectionStatus
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class ConnectionChatEndpointsTest {
    private lateinit var server: MockWebServer
    private lateinit var source: SqliteCloudDataSource

    @Before fun setup() {
        server = MockWebServer()
        server.start()
        val api = Retrofit.Builder().baseUrl(server.url("/v2/functions/"))
            .addConverterFactory(SqliteCloudClient.json.asConverterFactory("application/json".toMediaType()))
            .build().create(SqliteCloudApi::class.java)
        source = SqliteCloudDataSource(api)
    }

    @After fun cleanup() = server.shutdown()

    private fun respond(body: String) {
        server.enqueue(MockResponse().setBody(body))
    }

    private fun connection(status: String = "ACCEPTED", requester: String = "ana") =
        """{"id":"c1","solicitante_id":"$requester","destinatario_id":"beto","estado":"$status"}"""

    private fun request(path: String, expected: Map<String, String>) {
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v2/functions/$path", request.path)
        val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals(expected.keys, body.keys)
        expected.forEach { (key, value) ->
            assertEquals(value, body.getValue(key).jsonPrimitive.content)
        }
    }

    @Test fun writesUseSeparateFunctionsAndDoNotRequireReturnedRows() = runTest {
        repeat(4) { respond("""{"data":[],"metadata":{"changes":1}}""") }
        source.solicitarConexion("c1", "ana", "beto")
        source.aceptarConexion("beto", "c1")
        source.bloquearConexion("ana", "c1")
        source.enviarMensaje("m1", "ana", "c1", "Hola")
        request("solicitar_conexion", mapOf("id" to "c1", "usuario_id" to "ana", "destinatario_id" to "beto"))
        request("aceptar_conexion", mapOf("usuario_id" to "beto", "conexion_id" to "c1"))
        request("bloquear_conexion", mapOf("usuario_id" to "ana", "conexion_id" to "c1"))
        request("enviar_mensaje", mapOf("id" to "m1", "usuario_id" to "ana", "conexion_id" to "c1", "texto" to "Hola"))
        assertEquals(4, server.requestCount)
    }

    @Test fun readsUseSnakeCaseParametersAndMapServerRows() = runTest {
        val message = """{"id":"m1","conexion_id":"c1","emisor_id":"ana","texto":"Hola","enviado_en_millis":1700000000000}"""
        respond("""{"data":[${connection()}]}""")
        respond("""{"rows":[${connection()}]}""")
        respond("""{"data":[$message]}""")
        respond("""[$message]""")

        assertEquals(ConnectionStatus.ACCEPTED, source.listarConexiones("ana").single().status)
        assertEquals("beto", source.obtenerConexion("ana", "c1")!!.recipientId)
        assertEquals(1700000000000L, source.listarMensajesConexion("ana", "c1").single().sentAt.time)
        assertEquals("Hola", source.listarMensajesUsuario("ana").single().text)
        request("listar_conexiones", mapOf("usuario_id" to "ana"))
        request("obtener_conexion", mapOf("usuario_id" to "ana", "conexion_id" to "c1"))
        request("listar_mensajes_conexion", mapOf("usuario_id" to "ana", "conexion_id" to "c1"))
        request("listar_mensajes_usuario", mapOf("usuario_id" to "ana"))
    }

    @Test fun repositoryRejectsPendingAndOutsiderWithoutSending() = runTest {
        val repo = RemoteConnectionChatRepository(source)
        respond("""[${connection("PENDING")}]""")
        try {
            repo.sendMessage("ana", "c1", "Hola")
            fail("Debe rechazar una conexión pendiente")
        } catch (_: ExpectedFailure) { }
        respond("""[${connection(requester = "cami")}]""")
        try {
            repo.sendMessage("ana", "c1", "Hola")
            fail("Debe rechazar a un usuario ajeno")
        } catch (_: ExpectedFailure) { }
        repeat(2) {
            request("obtener_conexion", mapOf("usuario_id" to "ana", "conexion_id" to "c1"))
        }
        assertEquals(2, server.requestCount)
    }

    @Test fun repositoryDoesNotReportAcceptanceWhenUpdateChangesNothing() = runTest {
        val repo = RemoteConnectionChatRepository(source)
        respond("""[${connection("PENDING")}]""")
        respond("""{"data":[],"metadata":{"changes":0}}""")
        respond("""[${connection("PENDING")}]""")
        try {
            repo.acceptConnection("beto", "c1")
            fail("La lectura posterior debe confirmar el cambio")
        } catch (_: ExpectedFailure) { }
        request("obtener_conexion", mapOf("usuario_id" to "beto", "conexion_id" to "c1"))
        request("aceptar_conexion", mapOf("usuario_id" to "beto", "conexion_id" to "c1"))
        request("obtener_conexion", mapOf("usuario_id" to "beto", "conexion_id" to "c1"))
    }

    @Test fun failedWriteIsNotRetried() = runTest {
        server.enqueue(MockResponse().setResponseCode(500))
        try {
            source.enviarMensaje("m1", "ana", "c1", "Hola")
            fail("Debe propagar el error HTTP")
        } catch (e: HttpException) {
            assertEquals(500, e.code())
        }
        assertEquals(1, server.requestCount)
    }
}
