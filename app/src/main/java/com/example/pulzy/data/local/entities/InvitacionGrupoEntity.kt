package com.example.pulzy.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.pulzy.model.InviteStatus
import java.util.UUID

@Entity(
    tableName = "invitaciones_grupo",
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
            childColumns = ["destinatario_id"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["grupo_id"]),
        Index(value = ["destinatario_id"])
    ]
)
data class InvitacionGrupoEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "grupo_id") val grupoId: String,
    @ColumnInfo(name = "destinatario_id") val destinatarioId: String,
    @ColumnInfo(name = "estado") val estado: InviteStatus = InviteStatus.PENDING
)
