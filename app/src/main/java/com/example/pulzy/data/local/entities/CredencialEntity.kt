package com.example.pulzy.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "credenciales",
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
data class CredencialEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "usuario_id") val usuarioId: String,
    @ColumnInfo(name = "hash", typeAffinity = ColumnInfo.BLOB) val hash: ByteArray,
    @ColumnInfo(name = "sal", typeAffinity = ColumnInfo.BLOB) val sal: ByteArray,
    @ColumnInfo(name = "algoritmo") val algoritmo: String = "PBKDF2WithHmacSHA1",
    @ColumnInfo(name = "iteraciones") val iteraciones: Int = 100000
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CredencialEntity) return false
        return id == other.id && usuarioId == other.usuarioId
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + usuarioId.hashCode()
        return result
    }
}
