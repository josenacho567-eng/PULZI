package com.example.pulzy.data.remote

import com.example.pulzy.data.local.entities.CredencialEntity
import com.example.pulzy.data.local.entities.UsuarioEntity
import kotlinx.coroutines.test.runTest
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
import kotlinx.serialization.json.*

class SqliteCloudDataSourceTest {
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
    @After fun cleanup() { server.shutdown() }

    @Test fun registrationCallsThreeFunctionsInOrder() = runTest {
        repeat(3) { server.enqueue(MockResponse().setBody("""{"data":[],"metadata":{}}""")) }
        val user = UsuarioEntity(id = "u1", correo = "a@b.com", nombre = "Ana", universidad = "UPB")
        val credential = CredencialEntity(id = "c1", usuarioId = "u1",
            hash = byteArrayOf(1, -1), sal = byteArrayOf(2), iteraciones = 100000)
        source.registrarUsuarioCompleto(user, credential, setOf("Cultura", "Música"))

        val userRequest = server.takeRequest()
        assertEquals("/v2/functions/insert_usuario", userRequest.path)
        val userBody = Json.parseToJsonElement(userRequest.body.readUtf8()).jsonObject
        assertEquals("u1", userBody.getValue("usuario_id").jsonPrimitive.content)
        assertEquals("a@b.com", userBody.getValue("correo").jsonPrimitive.content)

        val credentialRequest = server.takeRequest()
        assertEquals("/v2/functions/insert_credencial", credentialRequest.path)
        val credentialBody = Json.parseToJsonElement(credentialRequest.body.readUtf8()).jsonObject
        assertEquals("c1", credentialBody.getValue("credencial_id").jsonPrimitive.content)
        assertEquals(listOf(1, -1), credentialBody.getValue("hash").jsonArray.map { it.jsonPrimitive.int })

        val topicsRequest = server.takeRequest()
        assertEquals("/v2/functions/insert_usuario_temas", topicsRequest.path)
        val topicsBody = Json.parseToJsonElement(topicsRequest.body.readUtf8()).jsonObject
        assertEquals("u1", topicsBody.getValue("usuario_id").jsonPrimitive.content)
        assertEquals(listOf("Cultura", "Música"), topicsBody.getValue("temas").jsonArray.map { it.jsonPrimitive.content })
    }

    @Test fun firebaseProfileInsertUsesSameFunctionParametersAsLegacyRegistration() = runTest {
        server.enqueue(MockResponse().setBody("""{"data":[],"metadata":{}}"""))
        val user = UsuarioEntity(
            id = "firebase-uid", correo = "ana@upb.edu", nombre = "Ana", universidad = "UPB"
        )
        source.insertUsuario(user)
        val request = server.takeRequest()
        assertEquals("/v2/functions/insert_usuario", request.path)
        val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals(setOf("usuario_id", "correo", "nombre", "universidad", "foto_uri", "correo_universitario"), body.keys)
        assertEquals("firebase-uid", body.getValue("usuario_id").jsonPrimitive.content)
        assertEquals("ana@upb.edu", body.getValue("correo").jsonPrimitive.content)
        assertEquals(JsonNull, body.getValue("foto_uri"))
        assertEquals(JsonNull, body.getValue("correo_universitario"))
        assertEquals(1, server.requestCount)
    }

    @Test fun firebaseProfileInsertPropagatesServerFailureWithoutRetryingWrite() = runTest {
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"error":"failed"}"""))
        try {
            source.insertUsuario(UsuarioEntity(
                id = "firebase-uid", correo = "ana@upb.edu", nombre = "Ana", universidad = "UPB"
            ))
            fail("Se esperaba HTTP 500")
        } catch (error: HttpException) {
            assertEquals(500, error.code())
            assertEquals(1, server.requestCount)
        }
    }

    @Test fun registrationStopsAfterFailedStep() = runTest {
        server.enqueue(MockResponse().setBody("""{"data":[],"metadata":{}}"""))
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"errors":[{"detail":"failed"}]}"""))
        val user = UsuarioEntity(id = "u1", correo = "a@b.com", nombre = "Ana", universidad = "UPB")
        val credential = CredencialEntity(id = "c1", usuarioId = "u1",
            hash = byteArrayOf(1), sal = byteArrayOf(2), iteraciones = 100000)

        try {
            source.registrarUsuarioCompleto(user, credential, setOf("Música"))
            fail("Se esperaba un error HTTP")
        } catch (_: HttpException) {
            assertEquals(2, server.requestCount)
        }
    }

    @Test fun atomicOperationsUseDedicatedFunctions() = runTest {
        repeat(4) { server.enqueue(MockResponse().setBody("""{"data":[],"metadata":{}}""")) }
        source.crearPlanConCreador("p1", "u1", "e1", "Salida", "CONFIRMED")
        source.crearGrupoConCreador("g1", "Grupo", "u1")
        source.aceptarInvitacionGrupo("i1", "u1")
        source.confirmarPagoConComprobante("pay1", "r1", "CONFIRMED", "receipt1", 123)
        assertEquals("/v2/functions/crear_plan_con_creador", server.takeRequest().path)
        assertEquals("/v2/functions/crear_grupo_con_creador", server.takeRequest().path)
        assertEquals("/v2/functions/aceptar_invitacion_grupo", server.takeRequest().path)
        val payment = server.takeRequest()
        assertEquals("/v2/functions/confirmar_pago_con_comprobante", payment.path)
        val body = Json.parseToJsonElement(payment.body.readUtf8()).jsonObject
        assertEquals("receipt1", body.getValue("comprobante_id").jsonPrimitive.content)
    }

    @Test fun profileUpdateUsesDocumentedColumns() = runTest {
        server.enqueue(MockResponse().setBody("""{"data":[],"metadata":{"elapsedMs":12}}"""))
        source.updateUsuario(UsuarioEntity(id = "u1", correo = "a@b.com",
            nombre = "Ana", universidad = "UPB"))
        val request = server.takeRequest()
        assertEquals("/v2/functions/update_usuario", request.path)
        val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("u1", body.getValue("id").jsonPrimitive.content)
        assertEquals(JsonNull, body.getValue("foto_uri"))
    }

    @Test fun verificationAndTopicsUpdatesUseDocumentedBodies() = runTest {
        server.enqueue(MockResponse().setBody("""{"data":[],"metadata":{}}"""))
        server.enqueue(MockResponse().setBody("""{"data":[],"metadata":{}}"""))
        source.updateVerificacion(com.example.pulzy.data.local.entities.VerificacionEntity(
            id = "v1", usuarioId = "u1", correoUniversitario = "a@upb.edu",
            estado = com.example.pulzy.model.VerificationStatus.APPROVED))
        source.updateUsuarioTemas("u1", setOf("Cultura", "Música"))
        val verification = server.takeRequest()
        assertEquals("/v2/functions/update_verificacion", verification.path)
        val verificationBody = Json.parseToJsonElement(verification.body.readUtf8()).jsonObject
        assertEquals("APPROVED", verificationBody.getValue("estado").jsonPrimitive.content)
        assertEquals("u1", verificationBody.getValue("usuario_id").jsonPrimitive.content)
        val topics = server.takeRequest()
        assertEquals("/v2/functions/update_usuario_temas", topics.path)
        val topicsBody = Json.parseToJsonElement(topics.body.readUtf8()).jsonObject
        assertEquals(listOf("Cultura", "Música"), topicsBody.getValue("nombres_temas").jsonArray.map { it.jsonPrimitive.content })
    }

    @Test fun newListingsUseDataEnvelope() = runTest {
        server.enqueue(MockResponse().setBody(
            """{"data":[{"id":"m1","autor_id":"u1","texto":"Hola","creado_en_millis":100}],"metadata":{"elapsedMs":2}}"""))
        server.enqueue(MockResponse().setBody(
            """{"data":[{"id":"c1","momento_id":"m1","autor_id":"u1","texto":"Bien","creado_en_millis":110}],"metadata":{}}"""))
        server.enqueue(MockResponse().setBody(
            """{"data":[{"id":"v1","nombre":"UPB","ubicacion":"La Paz","creador_id":"u1"}],"metadata":{}}"""))
        assertEquals("m1", source.momentos().single().id)
        assertEquals("m1", source.comentarios().single().momentoId)
        assertEquals("v1", source.establecimientos().single().id)
        assertEquals("/v2/functions/observe_momentos", server.takeRequest().path)
        assertEquals("/v2/functions/observe_todos_comentarios", server.takeRequest().path)
        assertEquals("/v2/functions/observe_establecimientos", server.takeRequest().path)
    }

    @Test fun userLookupUsesIdAndMapsSqlColumns() = runTest {
        server.enqueue(MockResponse().setBody("""{"data":[{"id":"u1","correo":"a@b.com","nombre":"Ana","universidad":"UPB","foto_uri":"photo","correo_universitario":null}],"metadata":{"connectedMs":44,"executedMs":28,"elapsedMs":73}}"""))
        val user = source.usuario("u1")!!
        assertEquals("photo", user.fotoUri)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v2/functions/get_usuario_by_id", request.path)
        assertEquals(buildJsonObject { put("id", "u1") }, Json.parseToJsonElement(request.body.readUtf8()))
    }
    @Test fun emptyLookupIsNull() = runTest {
        server.enqueue(MockResponse().setBody(
            """{"data":[],"metadata":{"connectedMs":166,"executedMs":27,"elapsedMs":193}}"""))
        assertNull(source.usuario("missing"))
    }
    @Test fun serverFailureIsNotReportedAsMissingUser() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        try {
            source.usuario("u1")
            fail("Expected HTTP failure")
        } catch (e: HttpException) { assertEquals(503, e.code()) }
    }
    @Test fun credentialBytesAreSentWithoutLoss() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        source.insertCredencial(CredencialEntity(id = "c1", usuarioId = "u1",
            hash = byteArrayOf(-128, 0, 127), sal = byteArrayOf(1, -1)))
        val request = server.takeRequest()
        assertEquals("/v2/functions/insert_credencial", request.path)
        val json = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals("u1", json.getValue("usuario_id").jsonPrimitive.content)
        assertEquals("c1", json.getValue("credencial_id").jsonPrimitive.content)
        assertFalse(json.containsKey("id"))
        assertEquals(listOf(-128, 0, 127), json.getValue("hash").jsonArray.map { it.jsonPrimitive.int })
    }
    @Test fun eventListingAndSavedIdsUseCloudEnvelope() = runTest {
        server.enqueue(MockResponse().setBody(
            """{"data":[{"id":"e1","titulo":"Charla","organizador":"UPB","fecha_millis":1000,"lugar":"Auditorio"}],"metadata":{}}"""))
        server.enqueue(MockResponse().setBody(
            """{"data":[{"evento_id":"e1"}],"metadata":{}}"""))
        assertEquals("e1", source.eventos().single().id)
        assertEquals(listOf("e1"), source.guardados("u1"))
        assertEquals("/v2/functions/observe_eventos", server.takeRequest().path)
        val saved = server.takeRequest()
        assertEquals("/v2/functions/get_eventos_guardados_ids", saved.path)
        assertEquals(buildJsonObject { put("usuario_id", "u1") },
            Json.parseToJsonElement(saved.body.readUtf8()))
    }

    @Test fun eventBooleanColumnsAcceptSqliteIntegersAndJsonBooleans() = runTest {
        for ((yes, no) in listOf("1" to "0", "true" to "false")) {
            server.enqueue(MockResponse().setBody(
                """{"data":[{"id":"e1","titulo":"Charla","organizador":"UPB","fecha_millis":1000,"lugar":"Auditorio","al_aire_libre":$yes,"inscripcion_cerrada":$no}]}"""))
            val event = source.eventos().single()
            assertTrue(event.alAireLibre)
            assertFalse(event.inscripcionCerrada)
            server.takeRequest()
        }
    }

    @Test fun venueLookupMapsCloudRow() = runTest {
        server.enqueue(MockResponse().setBody(
            """[{"id":"v1","nombre":"Local","ubicacion":"La Paz","creador_id":"u1"}]"""))
        val venue = source.establecimiento("v1")
        assertEquals("u1", venue?.creadorId)
        val request = server.takeRequest()
        assertEquals("/v2/functions/get_establecimiento_by_id", request.path)
        assertEquals(buildJsonObject { put("id", "v1") },
            Json.parseToJsonElement(request.body.readUtf8()))
    }
    @Test fun documentedEndpointUsesExpectedPathAndBody() = runTest {
        server.enqueue(MockResponse().setBody("""[{"id":"p1"}]"""))
        val body = buildJsonObject { put("usuario_id", "u1") }
        val result = source.execute(CloudFunction.OBSERVE_PLANES_CON_PARTICIPANTES_DEL_USUARIO, body)
        assertEquals("p1", result.jsonArray.single().jsonObject.getValue("id").jsonPrimitive.content)
        val request = server.takeRequest()
        assertEquals("/v2/functions/observe_planes_con_participantes_del_usuario", request.path)
        assertEquals(body, Json.parseToJsonElement(request.body.readUtf8()))
    }
    @Test fun savedIdsAndTopicsAcceptProjectedRows() = runTest {
        server.enqueue(MockResponse().setBody("""{"rows":[{"evento_id":"e1"}]}"""))
        server.enqueue(MockResponse().setBody("""[{"nombre":"Música"}]"""))
        assertEquals(listOf("e1"), source.guardados("u1"))
        assertEquals(listOf("Música"), source.temas("u1"))
    }
    @Test fun insertWithApplicationErrorFails() = runTest {
        server.enqueue(MockResponse().setBody("""{"error":"duplicate"}"""))
        try {
            source.insertCredencial(CredencialEntity(id = "c1", usuarioId = "u1",
                hash = byteArrayOf(1), sal = byteArrayOf(2)))
            fail("Expected application failure")
        } catch (_: IllegalStateException) { }
    }
    @Test fun errorsArrayOnHttp200StopsRegistrationBeforeFollowingWrites() = runTest {
        server.enqueue(MockResponse().setBody("""{"data":[],"errors":[{"detail":"private server detail"}]}"""))
        try {
            source.registrarUsuarioCompleto(
                UsuarioEntity(id = "u1", correo = "a@b.com", nombre = "Ana", universidad = "UPB"),
                CredencialEntity(id = "c1", usuarioId = "u1", hash = byteArrayOf(1), sal = byteArrayOf(2)),
                emptySet()
            )
            fail("Expected application failure")
        } catch (error: IllegalStateException) {
            assertEquals(1, server.requestCount)
            assertFalse(error.message.orEmpty().contains("private server detail"))
        }
    }

    @Test fun emptyErrorContainersDoNotRejectSuccessfulResponses() = runTest {
        for (error in listOf("null", "[]", "{}", "\"\"", "false")) {
            server.enqueue(MockResponse().setBody("""{"data":[],"error":$error,"errors":$error}"""))
            assertNull(source.usuario("missing"))
            server.takeRequest()
        }
    }

    @Test fun rowsAreUsedWhenDataIsNull() = runTest {
        server.enqueue(MockResponse().setBody("""{"data":null,"rows":[{"evento_id":"e1"}]}"""))
        assertEquals(listOf("e1"), source.guardados("u1"))
    }

    @Test fun genericWritesAcceptHttp204WithoutResponseBody() = runTest {
        repeat(3) { server.enqueue(MockResponse().setResponseCode(204)) }
        source.insertGuardado(com.example.pulzy.data.local.entities.EventoGuardadoEntity(
            usuarioId = "u1", eventoId = "e1"
        ))
        source.deleteGuardado("u1", "e1")
        source.updateUsuarioTemas("u1", setOf("Música"))
        assertEquals("/v2/functions/insert_evento_guardado", server.takeRequest().path)
        assertEquals("/v2/functions/delete_evento_guardado", server.takeRequest().path)
        assertEquals("/v2/functions/update_usuario_temas", server.takeRequest().path)
    }

    @Test fun registrationRejectsCredentialFromAnotherUserBeforeMakingRequests() = runTest {
        try {
            source.registrarUsuarioCompleto(
                UsuarioEntity(id = "u1", correo = "a@b.com", nombre = "Ana", universidad = "UPB"),
                CredencialEntity(id = "c1", usuarioId = "u2", hash = byteArrayOf(1), sal = byteArrayOf(2)),
                emptySet()
            )
            fail("Expected mismatched identity failure")
        } catch (_: IllegalArgumentException) {
            assertEquals(0, server.requestCount)
        }
    }

    @Test fun duplicateLookupRowsAreNotReportedAsMissingUser() = runTest {
        val row = """{"id":"u1","correo":"a@b.com","nombre":"Ana","universidad":"UPB"}"""
        server.enqueue(MockResponse().setBody("""{"data":[$row,$row]}"""))
        try {
            source.usuario("u1")
            fail("Expected invalid cardinality failure")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun successfulHttpWithErrorBodyFails() = runTest {
        server.enqueue(MockResponse().setBody("""{"error":"failed"}"""))
        try {
            source.usuario("u1")
            fail("Expected application failure")
        } catch (_: IllegalStateException) { }
    }
}
