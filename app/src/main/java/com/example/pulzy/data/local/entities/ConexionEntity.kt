package com.example.pulzy.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.pulzy.model.ConnectionStatus
import java.util.UUID

@Entity(
    tableName = "conexiones",
    foreignKeys = [
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["solicitante_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["destinatario_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["solicitante_id"]),
        Index(value = ["destinatario_id"]),
        Index(value = ["solicitante_id", "destinatario_id"], unique = true)
    ]
)
data class ConexionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "solicitante_id") val solicitanteId: String,
    @ColumnInfo(name = "destinatario_id") val destinatarioId: String,
    @ColumnInfo(name = "estado") val estado: ConnectionStatus = ConnectionStatus.PENDING
)
