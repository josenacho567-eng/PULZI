package com.example.pulzy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.pulzy.data.local.entities.PlanEntity
import com.example.pulzy.data.local.entities.PlanParticipanteEntity
import com.example.pulzy.data.local.entities.ReservaEntity
import com.example.pulzy.data.local.entities.ReservaParticipanteEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class BookingDao {

    @Query("SELECT * FROM planes")
    abstract fun observePlanes(): Flow<List<PlanEntity>>

    @Query("SELECT * FROM planes WHERE id = :id")
    abstract suspend fun getPlanById(id: String): PlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertPlan(plan: PlanEntity)

    @Query("SELECT * FROM plan_participantes WHERE plan_id = :planId")
    abstract suspend fun getParticipantesByPlanId(planId: String): List<PlanParticipanteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertPlanParticipante(participante: PlanParticipanteEntity)

    @Query("SELECT * FROM reservas")
    abstract fun observeReservas(): Flow<List<ReservaEntity>>

    @Query("SELECT * FROM reservas WHERE id = :id")
    abstract suspend fun getReservaById(id: String): ReservaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertReserva(reserva: ReservaEntity)

    @Query("SELECT * FROM reserva_participantes WHERE reserva_id = :reservaId")
    abstract suspend fun getParticipantesByReservaId(reservaId: String): List<ReservaParticipanteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertReservaParticipantes(participantes: List<ReservaParticipanteEntity>)

    @Transaction
    open suspend fun createReservaConParticipantes(reserva: ReservaEntity, participantes: List<ReservaParticipanteEntity>) {
        insertReserva(reserva)
        insertReservaParticipantes(participantes)
    }
}
