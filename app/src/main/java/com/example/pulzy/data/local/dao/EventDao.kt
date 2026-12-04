package com.example.pulzy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.pulzy.data.local.entities.EventoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {

    @Query("SELECT * FROM eventos ORDER BY fecha_millis ASC")
    fun observeEventos(): Flow<List<EventoEntity>>

    @Query("SELECT * FROM eventos WHERE id = :id")
    suspend fun getEventoById(id: String): EventoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvento(evento: EventoEntity)

    @Update
    suspend fun updateEvento(evento: EventoEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEventos(eventos: List<EventoEntity>)

    @Query("SELECT COUNT(*) FROM eventos")
    suspend fun countEventos(): Int
}
