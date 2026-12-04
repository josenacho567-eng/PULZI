package com.example.pulzy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.pulzy.data.local.entities.AccesoEstablecimientoEntity
import com.example.pulzy.data.local.entities.EstablecimientoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VenueDao {

    @Query("SELECT * FROM establecimientos ORDER BY nombre ASC")
    fun observeEstablecimientos(): Flow<List<EstablecimientoEntity>>

    @Query("SELECT * FROM establecimientos WHERE id = :id")
    suspend fun getEstablecimientoById(id: String): EstablecimientoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEstablecimiento(establecimiento: EstablecimientoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAcceso(acceso: AccesoEstablecimientoEntity)

    @Query("SELECT * FROM accesos_establecimiento WHERE establecimiento_id = :establecimientoId")
    suspend fun getAccesosByEstablecimientoId(establecimientoId: String): List<AccesoEstablecimientoEntity>

    @Query("SELECT * FROM accesos_establecimiento WHERE usuario_id = :usuarioId AND activo = 1")
    suspend fun getAccesosActivosByUsuarioId(usuarioId: String): List<AccesoEstablecimientoEntity>
}
