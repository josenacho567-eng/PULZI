package com.example.pulzy.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "comentarios",
    foreignKeys = [
        ForeignKey(
            entity = MomentoEntity::class,
            parentColumns = ["id"],
            childColumns = ["momento_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["autor_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["momento_id"]),
        Index(value = ["autor_id"])
    ]
)
data class ComentarioEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "momento_id") val momentoId: String,
    @ColumnInfo(name = "autor_id") val autorId: String,
    @ColumnInfo(name = "texto") val texto: String,
    @ColumnInfo(name = "creado_en_millis") val creadoEnMillis: Long
)
