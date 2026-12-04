package com.example.pulzy.data.local.entities

import androidx.room.Embedded
import androidx.room.Relation

data class PlanConParticipantes(
    @Embedded val plan: PlanEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "plan_id"
    )
    val participantes: List<PlanParticipanteEntity>
)

data class ReservaConParticipantes(
    @Embedded val reserva: ReservaEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "reserva_id"
    )
    val participantes: List<ReservaParticipanteEntity>
)

data class GrupoConMiembros(
    @Embedded val grupo: GrupoEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "grupo_id"
    )
    val miembros: List<GrupoMiembroEntity>
)
