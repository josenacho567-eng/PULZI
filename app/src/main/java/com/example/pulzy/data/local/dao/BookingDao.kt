package com.example.pulzy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.pulzy.data.local.entities.PlanConParticipantes
import com.example.pulzy.data.local.entities.PlanEntity
import com.example.pulzy.data.local.entities.PlanParticipanteEntity
import com.example.pulzy.data.local.entities.ReservaConParticipantes
import com.example.pulzy.data.local.entities.ReservaEntity
import com.example.pulzy.data.local.entities.ReservaParticipanteEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class BookingDao {

    @Query("SELECT * FROM planes")
    abstract fun observePlanes(): Flow<List<PlanEntity>>

    @Transaction
    @Query(
        """
        SELECT DISTINCT p.* FROM planes p
        LEFT JOIN plan_participantes pp ON p.id = pp.plan_id
        WHERE p.creador_id = :userId OR pp.usuario_id = :userId
        """
    )
    abstract fun observePlanesConParticipantesDelUsuario(userId: String): Flow<List<PlanConParticipantes>>

    @Query("SELECT * FROM planes WHERE id = :id")
    abstract suspend fun getPlanById(id: String): PlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertPlan(plan: PlanEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertPlanAbort(plan: PlanEntity)

    @Query("SELECT * FROM plan_participantes WHERE plan_id = :planId")
    abstract suspend fun getParticipantesByPlanId(planId: String): List<PlanParticipanteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertPlanParticipante(participante: PlanParticipanteEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertPlanParticipanteAbort(participante: PlanParticipanteEntity)

    @Query("SELECT * FROM reservas")
    abstract fun observeReservas(): Flow<List<ReservaEntity>>

    @Transaction
    @Query(
        """
        SELECT DISTINCT r.* FROM reservas r
        INNER JOIN planes p ON r.plan_id = p.id
        LEFT JOIN plan_participantes pp ON p.id = pp.plan_id
        LEFT JOIN reserva_participantes rp ON r.id = rp.reserva_id
        WHERE p.creador_id = :userId OR pp.usuario_id = :userId OR rp.usuario_id = :userId
        """
    )
    abstract fun observeReservasConParticipantesDelUsuario(userId: String): Flow<List<ReservaConParticipantes>>

    @Query("SELECT * FROM reservas WHERE id = :id")
    abstract suspend fun getReservaById(id: String): ReservaEntity?

    @Query("SELECT COUNT(*) FROM reservas WHERE plan_id = :planId AND estado != 'CANCELED'")
    abstract suspend fun countActiveReservasByPlanId(planId: String): Int

    @Query(
        """
        SELECT rp.usuario_id FROM reserva_participantes rp
        INNER JOIN reservas r ON rp.reserva_id = r.id
        WHERE r.evento_id = :eventoId AND r.estado != 'CANCELED'
        """
    )
    abstract suspend fun getActiveParticipantIdsByEventId(eventoId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertReserva(reserva: ReservaEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertReservaAbort(reserva: ReservaEntity)

    @Update
    abstract suspend fun updateReserva(reserva: ReservaEntity)

    @Query("SELECT * FROM reserva_participantes WHERE reserva_id = :reservaId")
    abstract suspend fun getParticipantesByReservaId(reservaId: String): List<ReservaParticipanteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertReservaParticipantes(participantes: List<ReservaParticipanteEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertReservaParticipantesAbort(participantes: List<ReservaParticipanteEntity>)

    @Transaction
    open suspend fun createReservaConParticipantes(reserva: ReservaEntity, participantes: List<ReservaParticipanteEntity>) {
        insertReservaAbort(reserva)
        insertReservaParticipantesAbort(participantes)
    }
}
