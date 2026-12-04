package com.example.pulzy.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "reserva_participantes",
    primaryKeys = ["reserva_id", "usuario_id"],
    foreignKeys = [
        ForeignKey(
            entity = ReservaEntity::class,
            parentColumns = ["id"],
            childColumns = ["reserva_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["usuario_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["reserva_id"]),
        Index(value = ["usuario_id"])
    ]
)
data class ReservaParticipanteEntity(
    @ColumnInfo(name = "reserva_id") val reservaId: String,
    @ColumnInfo(name = "usuario_id") val usuarioId: String
)
