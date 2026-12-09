package com.example.pulzy.data.remote

import com.example.pulzy.data.local.entities.*
import com.example.pulzy.model.VerificationStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UsuarioDto(
    val id: String,
    @SerialName("correo") val correo: String,
    @SerialName("nombre") val nombre: String,
    @SerialName("universidad") val universidad: String,
    @SerialName("foto_uri") val fotoUri: String? = null,
    @SerialName("correo_universitario") val correoUniversitario: String? = null
)

fun UsuarioDto.toEntity() = UsuarioEntity(id = id, correo = correo, nombre = nombre, universidad = universidad, fotoUri = fotoUri, correoUniversitario = correoUniversitario)
fun UsuarioEntity.toDto() = UsuarioDto(id = id, correo = correo, nombre = nombre, universidad = universidad, fotoUri = fotoUri, correoUniversitario = correoUniversitario)

@Serializable
data class CredencialDto(
    val id: String,
    @SerialName("usuario_id") val usuarioId: String,
    @SerialName("hash") val hash: ByteArray,
    @SerialName("sal") val sal: ByteArray,
    @SerialName("algoritmo") val algoritmo: String = "PBKDF2WithHmacSHA1",
    @SerialName("iteraciones") val iteraciones: Int = 100000
)

fun CredencialDto.toEntity() = CredencialEntity(id = id, usuarioId = usuarioId, hash = hash, sal = sal, algoritmo = algoritmo, iteraciones = iteraciones)
fun CredencialEntity.toDto() = CredencialDto(id = id, usuarioId = usuarioId, hash = hash, sal = sal, algoritmo = algoritmo, iteraciones = iteraciones)

@Serializable
data class VerificacionDto(
    val id: String,
    @SerialName("usuario_id") val usuarioId: String,
    @SerialName("correo_universitario") val correoUniversitario: String,
    @SerialName("estado") val estado: VerificationStatus = VerificationStatus.PENDING
)

fun VerificacionDto.toEntity() = VerificacionEntity(id = id, usuarioId = usuarioId, correoUniversitario = correoUniversitario, estado = estado)
fun VerificacionEntity.toDto() = VerificacionDto(id = id, usuarioId = usuarioId, correoUniversitario = correoUniversitario, estado = estado)

@Serializable
data class EventoDto(
    val id: String,
    @SerialName("titulo") val titulo: String,
    @SerialName("tema_id") val temaId: String? = null,
    @SerialName("creador_id") val creadorId: String? = null,
    @SerialName("establecimiento_id") val establecimientoId: String? = null,
    @SerialName("organizador") val organizador: String,
    @SerialName("fecha_millis") val fechaMillis: Long,
    @SerialName("lugar") val lugar: String,
    @SerialName("descripcion") val descripcion: String = "",
    @SerialName("latitud") val latitud: Double? = null,
    @SerialName("longitud") val longitud: Double? = null,
    @SerialName("direccion_legible") val direccionLegible: String? = null,
    @Serializable(with = SqliteBooleanSerializer::class)
    @SerialName("al_aire_libre") val alAireLibre: Boolean = false,
    @SerialName("cupo") val cupo: Int = 100,
    @SerialName("precio_centavos") val precioCentavos: Int = 0,
    @Serializable(with = SqliteBooleanSerializer::class)
    @SerialName("inscripcion_cerrada") val inscripcionCerrada: Boolean = false
)

fun EventoDto.toEntity() = EventoEntity(id = id, titulo = titulo, temaId = temaId, creadorId = creadorId, establecimientoId = establecimientoId, organizador = organizador, fechaMillis = fechaMillis, lugar = lugar, descripcion = descripcion, latitud = latitud, longitud = longitud, direccionLegible = direccionLegible, alAireLibre = alAireLibre, cupo = cupo, precioCentavos = precioCentavos, inscripcionCerrada = inscripcionCerrada)
fun EventoEntity.toDto() = EventoDto(id = id, titulo = titulo, temaId = temaId, creadorId = creadorId, establecimientoId = establecimientoId, organizador = organizador, fechaMillis = fechaMillis, lugar = lugar, descripcion = descripcion, latitud = latitud, longitud = longitud, direccionLegible = direccionLegible, alAireLibre = alAireLibre, cupo = cupo, precioCentavos = precioCentavos, inscripcionCerrada = inscripcionCerrada)

@Serializable
data class EstablecimientoDto(
    val id: String,
    val nombre: String,
    val ubicacion: String,
    @SerialName("creador_id") val creadorId: String
)
fun EstablecimientoDto.toEntity() = EstablecimientoEntity(id, nombre, ubicacion, creadorId)
fun EstablecimientoEntity.toDto() = EstablecimientoDto(id, nombre, ubicacion, creadorId)

@Serializable
data class AccesoDto(
    val id: String,
    @SerialName("establecimiento_id") val establecimientoId: String,
    @SerialName("usuario_id") val usuarioId: String,
    val rol: com.example.pulzy.model.VenueRole,
    @Serializable(with = SqliteBooleanSerializer::class)
    val activo: Boolean
)
fun AccesoDto.toEntity() = AccesoEstablecimientoEntity(id, establecimientoId, usuarioId, rol, activo)
fun AccesoEstablecimientoEntity.toDto() = AccesoDto(id, establecimientoId, usuarioId, rol, activo)

@Serializable
data class MomentoDto(
    val id: String,
    @SerialName("autor_id") val autorId: String,
    val texto: String,
    @SerialName("creado_en_millis") val creadoEnMillis: Long
)
fun MomentoDto.toEntity() = MomentoEntity(id, autorId, texto, creadoEnMillis)
fun MomentoEntity.toDto() = MomentoDto(id, autorId, texto, creadoEnMillis)

@Serializable
data class ComentarioDto(
    val id: String,
    @SerialName("momento_id") val momentoId: String,
    @SerialName("autor_id") val autorId: String,
    val texto: String,
    @SerialName("creado_en_millis") val creadoEnMillis: Long
)
fun ComentarioDto.toEntity() = ComentarioEntity(id, momentoId, autorId, texto, creadoEnMillis)
fun ComentarioEntity.toDto() = ComentarioDto(id, momentoId, autorId, texto, creadoEnMillis)

@Serializable
data class TemaDto(
    val id: String,
    @SerialName("nombre") val nombre: String
)

fun TemaDto.toEntity() = TemaEntity(id = id, nombre = nombre)
fun TemaEntity.toDto() = TemaDto(id = id, nombre = nombre)

