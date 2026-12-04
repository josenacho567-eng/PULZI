package com.example.pulzy.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "eventos",
    foreignKeys = [
        ForeignKey(
            entity = TemaEntity::class,
            parentColumns = ["id"],
            childColumns = ["tema_id"],
            onDelete = ForeignKey.SET_NULL,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["creador_id"],
            onDelete = ForeignKey.SET_NULL,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = EstablecimientoEntity::class,
            parentColumns = ["id"],
            childColumns = ["establecimiento_id"],
            onDelete = ForeignKey.SET_NULL,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["tema_id"]),
        Index(value = ["creador_id"]),
        Index(value = ["establecimiento_id"])
    ]
)
data class EventoEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "titulo") val titulo: String,
    @ColumnInfo(name = "tema_id") val temaId: String? = null,
    @ColumnInfo(name = "creador_id") val creadorId: String? = null,
    @ColumnInfo(name = "establecimiento_id") val establecimientoId: String? = null,
    @ColumnInfo(name = "organizador") val organizador: String,
    @ColumnInfo(name = "fecha_millis") val fechaMillis: Long,
    @ColumnInfo(name = "lugar") val lugar: String,
    @ColumnInfo(name = "descripcion") val descripcion: String = "",
    @ColumnInfo(name = "latitud") val latitud: Double? = null,
    @ColumnInfo(name = "longitud") val longitud: Double? = null,
    @ColumnInfo(name = "direccion_legible") val direccionLegible: String? = null,
    @ColumnInfo(name = "al_aire_libre") val alAireLibre: Boolean = false,
    @ColumnInfo(name = "cupo") val cupo: Int = 100,
    @ColumnInfo(name = "precio_centavos") val precioCentavos: Int = 0,
    @ColumnInfo(name = "inscripcion_cerrada") val inscripcionCerrada: Boolean = false
)
