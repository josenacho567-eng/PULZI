package com.example.pulzy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.pulzy.data.local.entities.ComprobanteEntity
import com.example.pulzy.data.local.entities.PagoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {

    @Query("SELECT * FROM pagos")
    fun observePagos(): Flow<List<PagoEntity>>

    @Query("SELECT * FROM pagos WHERE id = :id")
    suspend fun getPagoById(id: String): PagoEntity?

    @Query("SELECT * FROM pagos WHERE LOWER(referencia) = LOWER(:referencia)")
    suspend fun getPagoByReferencia(referencia: String): PagoEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPago(pago: PagoEntity)

    @Query("SELECT * FROM comprobantes")
    fun observeComprobantes(): Flow<List<ComprobanteEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertComprobante(comprobante: ComprobanteEntity)

    @Query("SELECT * FROM comprobantes WHERE pago_id = :pagoId")
    suspend fun getComprobanteByPagoId(pagoId: String): ComprobanteEntity?
}
