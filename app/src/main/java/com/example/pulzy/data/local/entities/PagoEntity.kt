package com.example.pulzy.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.pulzy.model.PaymentStatus
import java.util.UUID

@Entity(
    tableName = "pagos",
    foreignKeys = [
        ForeignKey(
            entity = ReservaEntity::class,
            parentColumns = ["id"],
            childColumns = ["reserva_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["pagador_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["reserva_id"]),
        Index(value = ["pagador_id"]),
        Index(value = ["referencia"], unique = true)
    ]
)
data class PagoEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "reserva_id") val reservaId: String,
    @ColumnInfo(name = "pagador_id") val pagadorId: String,
    @ColumnInfo(name = "referencia", collate = ColumnInfo.NOCASE) val referencia: String,
    @ColumnInfo(name = "monto_centavos") val montoCentavos: Int,
    @ColumnInfo(name = "estado") val estado: PaymentStatus = PaymentStatus.REGISTERED
)
