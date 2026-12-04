package com.example.pulzy.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "grupo_miembros",
    primaryKeys = ["grupo_id", "usuario_id"],
    foreignKeys = [
        ForeignKey(
            entity = GrupoEntity::class,
            parentColumns = ["id"],
            childColumns = ["grupo_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["usuario_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["grupo_id"]),
        Index(value = ["usuario_id"])
    ]
)
data class GrupoMiembroEntity(
    @ColumnInfo(name = "grupo_id") val grupoId: String,
    @ColumnInfo(name = "usuario_id") val usuarioId: String
)
