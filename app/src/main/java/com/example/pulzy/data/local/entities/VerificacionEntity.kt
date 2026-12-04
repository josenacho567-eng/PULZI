package com.example.pulzy.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.pulzy.model.VerificationStatus
import java.util.UUID

@Entity(
    tableName = "verificaciones",
    foreignKeys = [
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["usuario_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["usuario_id"], unique = true)
    ]
)
data class VerificacionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "usuario_id") val usuarioId: String,
    @ColumnInfo(name = "correo_universitario") val correoUniversitario: String,
    @ColumnInfo(name = "estado") val estado: VerificationStatus = VerificationStatus.PENDING
)
