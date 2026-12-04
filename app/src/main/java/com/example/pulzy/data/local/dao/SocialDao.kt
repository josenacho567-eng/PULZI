package com.example.pulzy.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.pulzy.data.local.entities.ComentarioEntity
import com.example.pulzy.data.local.entities.ConexionEntity
import com.example.pulzy.data.local.entities.GrupoConMiembros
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

    @Transaction
    @Query(
        """
        SELECT DISTINCT g.* FROM grupos g
        INNER JOIN grupo_miembros gm ON g.id = gm.grupo_id
        WHERE gm.usuario_id = :userId
        """
    )
    fun observeGruposConMiembrosDelUsuario(userId: String): Flow<List<GrupoConMiembros>>

    @Query("SELECT * FROM grupos WHERE id = :id")
    suspend fun getGrupoById(id: String): GrupoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrupo(grupo: GrupoEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGrupoAbort(grupo: GrupoEntity)

    @Query("SELECT usuario_id FROM grupo_miembros WHERE grupo_id = :grupoId")
    suspend fun getMiembrosByGrupoId(grupoId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrupoMiembro(miembro: GrupoMiembroEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGrupoMiembroAbort(miembro: GrupoMiembroEntity)

    @Query("SELECT * FROM invitaciones_grupo WHERE destinatario_id = :usuarioId")
    suspend fun getInvitacionesByUsuarioId(usuarioId: String): List<InvitacionGrupoEntity>

    @Query("SELECT * FROM invitaciones_grupo WHERE destinatario_id = :usuarioId")
    fun observeInvitacionesDelUsuario(usuarioId: String): Flow<List<InvitacionGrupoEntity>>

    @Query("SELECT * FROM invitaciones_grupo WHERE id = :id")
    suspend fun getInvitacionById(id: String): InvitacionGrupoEntity?

    @Query(
        """
        SELECT COUNT(*) FROM invitaciones_grupo
        WHERE grupo_id = :grupoId AND destinatario_id = :destinatarioId AND estado = 'PENDING'
        """
    )
    suspend fun countPendingInvitacion(grupoId: String, destinatarioId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvitacionGrupo(invitacion: InvitacionGrupoEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInvitacionGrupoAbort(invitacion: InvitacionGrupoEntity)

    @Update
    suspend fun updateInvitacionGrupo(invitacion: InvitacionGrupoEntity)

    @Query("SELECT * FROM conexiones WHERE id = :id")
    suspend fun getConexionById(id: String): ConexionEntity?

    @Query("SELECT * FROM conexiones WHERE solicitante_id = :usuarioId OR destinatario_id = :usuarioId")
    suspend fun getConexionesByUsuarioId(usuarioId: String): List<ConexionEntity>

    @Query("SELECT * FROM conexiones WHERE solicitante_id = :usuarioId OR destinatario_id = :usuarioId")
    fun observeConexionesDelUsuario(usuarioId: String): Flow<List<ConexionEntity>>

    @Query("SELECT * FROM conexiones WHERE (solicitante_id = :u1 AND destinatario_id = :u2) OR (solicitante_id = :u2 AND destinatario_id = :u1)")
    suspend fun getConexionEntre(u1: String, u2: String): ConexionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConexion(conexion: ConexionEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertConexionAbort(conexion: ConexionEntity)

    @Update
    suspend fun updateConexion(conexion: ConexionEntity)

    @Query("SELECT * FROM mensajes WHERE conexion_id = :conexionId ORDER BY enviado_en_millis ASC")
    fun observeMensajesByConexionId(conexionId: String): Flow<List<MensajeEntity>>

    @Query(
        """
        SELECT m.* FROM mensajes m
        INNER JOIN conexiones c ON m.conexion_id = c.id
        WHERE c.solicitante_id = :userId OR c.destinatario_id = :userId
        ORDER BY m.enviado_en_millis ASC
        """
    )
    fun observeMensajesDelUsuario(userId: String): Flow<List<MensajeEntity>>

    @Query(
        """
        SELECT m.* FROM mensajes m
        INNER JOIN conexiones c ON m.conexion_id = c.id
        WHERE m.conexion_id = :conexionId
          AND (c.solicitante_id = :userId OR c.destinatario_id = :userId)
        ORDER BY m.enviado_en_millis ASC
        """
    )
    fun observeConversacionDelUsuario(userId: String, conexionId: String): Flow<List<MensajeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMensaje(mensaje: MensajeEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMensajeAbort(mensaje: MensajeEntity)

    @Query("SELECT * FROM momentos ORDER BY creado_en_millis DESC")
    fun observeMomentos(): Flow<List<MomentoEntity>>

    @Query("SELECT * FROM momentos ORDER BY creado_en_millis ASC")
    fun observeMomentosOrdenados(): Flow<List<MomentoEntity>>

    @Query("SELECT * FROM momentos WHERE id = :id")
    suspend fun getMomentoById(id: String): MomentoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMomento(momento: MomentoEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMomentoAbort(momento: MomentoEntity)

    @Query("SELECT * FROM comentarios WHERE momento_id = :momentoId ORDER BY creado_en_millis ASC")
    fun observeComentariosByMomentoId(momentoId: String): Flow<List<ComentarioEntity>>

    @Query("SELECT * FROM comentarios ORDER BY creado_en_millis ASC")
    fun observeTodosComentarios(): Flow<List<ComentarioEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComentario(comentario: ComentarioEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertComentarioAbort(comentario: ComentarioEntity)
}
