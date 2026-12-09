package com.example.pulzy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.pulzy.data.local.entities.CredencialEntity
import com.example.pulzy.data.local.entities.EventoGuardadoEntity
import com.example.pulzy.data.local.entities.TemaEntity
import com.example.pulzy.data.local.entities.UsuarioEntity
import com.example.pulzy.data.local.entities.UsuarioTemaEntity
import com.example.pulzy.data.local.entities.VerificacionEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class UserDao {

    @androidx.room.Upsert
    abstract suspend fun upsertUsuario(usuario: UsuarioEntity)

    @Query("SELECT * FROM usuarios WHERE id = :id")
    abstract suspend fun getUsuarioById(id: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE id = :id")
    abstract fun observeUsuarioById(id: String): Flow<UsuarioEntity?>

    @Query("SELECT * FROM usuarios WHERE LOWER(correo) = LOWER(:correo)")
    abstract suspend fun getUsuarioByCorreo(correo: String): UsuarioEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertUsuario(usuario: UsuarioEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertCredencial(credencial: CredencialEntity)

    @Transaction
    open suspend fun registerCompleto(usuario: UsuarioEntity, credencial: CredencialEntity, temas: Set<String>) {
        insertUsuario(usuario)
        insertCredencial(credencial)
        updateUsuarioTemas(usuario.id, temas)
    }

    @Query("SELECT * FROM credenciales WHERE usuario_id = :usuarioId")
    abstract suspend fun getCredencialByUsuarioId(usuarioId: String): CredencialEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertVerificacion(verificacion: VerificacionEntity)

    @Query("SELECT * FROM verificaciones WHERE usuario_id = :usuarioId")
    abstract suspend fun getVerificacionByUsuarioId(usuarioId: String): VerificacionEntity?

    @Query("SELECT * FROM verificaciones WHERE usuario_id = :usuarioId")
    abstract fun observeVerificacionByUsuarioId(usuarioId: String): Flow<VerificacionEntity?>

    @Query("SELECT * FROM temas ORDER BY nombre ASC")
    abstract fun observeTemas(): Flow<List<TemaEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertTemas(temas: List<TemaEntity>)

    @Query("SELECT t.nombre FROM temas t INNER JOIN usuario_temas ut ON t.id = ut.tema_id WHERE ut.usuario_id = :usuarioId")
    abstract suspend fun getTemasByUsuarioId(usuarioId: String): List<String>

    @Query("SELECT t.nombre FROM temas t INNER JOIN usuario_temas ut ON t.id = ut.tema_id WHERE ut.usuario_id = :usuarioId")
    abstract fun observeTemasByUsuarioId(usuarioId: String): Flow<List<String>>

    @Query("DELETE FROM usuario_temas WHERE usuario_id = :usuarioId")
    abstract suspend fun deleteTemasByUsuarioId(usuarioId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertUsuarioTemas(usuarioTemas: List<UsuarioTemaEntity>)

    @Transaction
    open suspend fun updateUsuarioTemas(usuarioId: String, temasNombres: Set<String>) {
        deleteTemasByUsuarioId(usuarioId)
        val todosTemas = getTodosTemas()
        val mapasTemas = todosTemas.associateBy { it.nombre.lowercase() }
        val entidadesInsertar = temasNombres.mapNotNull { nombre ->
            mapasTemas[nombre.lowercase()]?.let { temaEntity ->
                UsuarioTemaEntity(usuarioId = usuarioId, temaId = temaEntity.id)
            }
        }
        if (entidadesInsertar.isNotEmpty()) {
            insertUsuarioTemas(entidadesInsertar)
        }
    }

    @Query("SELECT * FROM temas")
    abstract suspend fun getTodosTemas(): List<TemaEntity>

    @Query("SELECT evento_id FROM eventos_guardados WHERE usuario_id = :usuarioId")
    abstract suspend fun getEventosGuardadosIds(usuarioId: String): List<String>

    @Query("SELECT evento_id FROM eventos_guardados WHERE usuario_id = :usuarioId")
    abstract fun observeEventosGuardadosIds(usuarioId: String): Flow<List<String>>

    @Query("SELECT * FROM eventos_guardados")
    abstract fun observeTodosEventosGuardados(): Flow<List<EventoGuardadoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertEventoGuardado(guardado: EventoGuardadoEntity)

    @Query("DELETE FROM eventos_guardados WHERE usuario_id = :usuarioId AND evento_id = :eventoId")
    abstract suspend fun deleteEventoGuardado(usuarioId: String, eventoId: String)
}
