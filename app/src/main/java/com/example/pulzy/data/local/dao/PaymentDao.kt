package com.example.pulzy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.pulzy.data.local.entities.ComprobanteEntity
import com.example.pulzy.data.local.entities.PagoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {

    @Query("SELECT * FROM pagos")
    fun observePagos(): Flow<List<PagoEntity>>

    @Query("SELECT * FROM pagos WHERE pagador_id = :userId")
    fun observePagosDelUsuario(userId: String): Flow<List<PagoEntity>>

    @Query("SELECT * FROM pagos WHERE id = :id")
    suspend fun getPagoById(id: String): PagoEntity?

    @Query("SELECT * FROM pagos WHERE LOWER(referencia) = LOWER(:referencia)")
    suspend fun getPagoByReferencia(referencia: String): PagoEntity?

    @Query("SELECT COALESCE(SUM(monto_centavos), 0) FROM pagos WHERE reserva_id = :reservaId AND estado = 'REGISTERED'")
    suspend fun sumRegisteredAmountByReservaId(reservaId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPago(pago: PagoEntity)

    @Update
    suspend fun updatePago(pago: PagoEntity)

    @Query("SELECT * FROM comprobantes")
    fun observeComprobantes(): Flow<List<ComprobanteEntity>>

    @Query(
        """
        SELECT c.* FROM comprobantes c
        INNER JOIN pagos p ON c.pago_id = p.id
        WHERE p.pagador_id = :userId
        ORDER BY c.emitido_en_millis ASC
        """
    )
    fun observeComprobantesDelUsuario(userId: String): Flow<List<ComprobanteEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertComprobante(comprobante: ComprobanteEntity)

    @Query("SELECT * FROM comprobantes WHERE pago_id = :pagoId")
    suspend fun getComprobanteByPagoId(pagoId: String): ComprobanteEntity?
}
