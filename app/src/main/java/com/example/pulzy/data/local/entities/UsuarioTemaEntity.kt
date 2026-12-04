package com.example.pulzy.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "usuario_temas",
    primaryKeys = ["usuario_id", "tema_id"],
    foreignKeys = [
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["usuario_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TemaEntity::class,
            parentColumns = ["id"],
            childColumns = ["tema_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["usuario_id"]),
        Index(value = ["tema_id"])
    ]
)
data class UsuarioTemaEntity(
    @ColumnInfo(name = "usuario_id") val usuarioId: String,
    @ColumnInfo(name = "tema_id") val temaId: String
)
