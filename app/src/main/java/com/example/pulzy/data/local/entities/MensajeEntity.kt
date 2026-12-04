package com.example.pulzy.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "mensajes",
    foreignKeys = [
        ForeignKey(
            entity = ConexionEntity::class,
            parentColumns = ["id"],
            childColumns = ["conexion_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["emisor_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["conexion_id"]),
        Index(value = ["emisor_id"])
    ]
)
data class MensajeEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "conexion_id") val conexionId: String,
    @ColumnInfo(name = "emisor_id") val emisorId: String,
    @ColumnInfo(name = "texto") val texto: String,
    @ColumnInfo(name = "enviado_en_millis") val enviadoEnMillis: Long
)
