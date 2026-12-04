package com.example.pulzy.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.pulzy.model.ReservationStatus
import java.util.UUID

@Entity(
    tableName = "reservas",
    foreignKeys = [
        ForeignKey(
            entity = PlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["plan_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = EventoEntity::class,
            parentColumns = ["id"],
            childColumns = ["evento_id"],
            onDelete = ForeignKey.RESTRICT,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["plan_id"]),
        Index(value = ["evento_id"])
    ]
)
data class ReservaEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "plan_id") val planId: String,
    @ColumnInfo(name = "evento_id") val eventoId: String,
    @ColumnInfo(name = "total_centavos") val totalCentavos: Int,
    @ColumnInfo(name = "pagado_centavos") val pagadoCentavos: Int = 0,
    @ColumnInfo(name = "expira_en_millis") val expiraEnMillis: Long,
    @ColumnInfo(name = "estado") val estado: ReservationStatus = ReservationStatus.PENDING
)
