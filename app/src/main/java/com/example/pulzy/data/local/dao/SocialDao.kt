package com.example.pulzy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.pulzy.data.local.entities.ComentarioEntity
import com.example.pulzy.data.local.entities.ConexionEntity
import com.example.pulzy.data.local.entities.GrupoEntity
import com.example.pulzy.data.local.entities.GrupoMiembroEntity
import com.example.pulzy.data.local.entities.InvitacionGrupoEntity
import com.example.pulzy.data.local.entities.MensajeEntity
import com.example.pulzy.data.local.entities.MomentoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SocialDao {

    @Query("SELECT * FROM grupos")
    fun observeGrupos(): Flow<List<GrupoEntity>>

    @Query("SELECT * FROM grupos WHERE id = :id")
    suspend fun getGrupoById(id: String): GrupoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrupo(grupo: GrupoEntity)

    @Query("SELECT usuario_id FROM grupo_miembros WHERE grupo_id = :grupoId")
    suspend fun getMiembrosByGrupoId(grupoId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrupoMiembro(miembro: GrupoMiembroEntity)

    @Query("SELECT * FROM invitaciones_grupo WHERE destinatario_id = :usuarioId")
    suspend fun getInvitacionesByUsuarioId(usuarioId: String): List<InvitacionGrupoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvitacionGrupo(invitacion: InvitacionGrupoEntity)

    @Query("SELECT * FROM conexiones WHERE solicitante_id = :usuarioId OR destinatario_id = :usuarioId")
    suspend fun getConexionesByUsuarioId(usuarioId: String): List<ConexionEntity>

    @Query("SELECT * FROM conexiones WHERE (solicitante_id = :u1 AND destinatario_id = :u2) OR (solicitante_id = :u2 AND destinatario_id = :u1)")
    suspend fun getConexionEntre(u1: String, u2: String): ConexionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConexion(conexion: ConexionEntity)

    @Query("SELECT * FROM mensajes WHERE conexion_id = :conexionId ORDER BY enviado_en_millis ASC")
    fun observeMensajesByConexionId(conexionId: String): Flow<List<MensajeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMensaje(mensaje: MensajeEntity)

    @Query("SELECT * FROM momentos ORDER BY creado_en_millis DESC")
    fun observeMomentos(): Flow<List<MomentoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMomento(momento: MomentoEntity)

    @Query("SELECT * FROM comentarios WHERE momento_id = :momentoId ORDER BY creado_en_millis ASC")
    fun observeComentariosByMomentoId(momentoId: String): Flow<List<ComentarioEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComentario(comentario: ComentarioEntity)
}
