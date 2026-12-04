package com.example.pulzy.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "comprobantes",
    foreignKeys = [
        ForeignKey(
            entity = PagoEntity::class,
            parentColumns = ["id"],
            childColumns = ["pago_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ReservaEntity::class,
            parentColumns = ["id"],
            childColumns = ["reserva_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["pago_id"], unique = true),
        Index(value = ["reserva_id"])
    ]
)
data class ComprobanteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "pago_id") val pagoId: String,
    @ColumnInfo(name = "reserva_id") val reservaId: String,
    @ColumnInfo(name = "referencia") val referencia: String,
    @ColumnInfo(name = "monto_centavos") val montoCentavos: Int,
    @ColumnInfo(name = "emitido_en_millis") val emitidoEnMillis: Long
)
