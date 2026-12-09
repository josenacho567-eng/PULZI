package com.example.pulzy.data.remote

import com.example.pulzy.data.local.dao.SocialDao
import com.example.pulzy.data.local.entities.ComentarioEntity
import com.example.pulzy.data.local.entities.MomentoEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Operaciones de momentos migradas a SQLite Cloud; el resto sigue en el DAO local. */
class HybridSocialDao(
    private val local: SocialDao,
    private val remote: SqliteCloudDataSource
) : SocialDao by local {
    private val refresh = MutableStateFlow(0)

    override fun observeMomentos() =
        refresh.map { remote.momentos().sortedByDescending { it.creadoEnMillis } }

    override fun observeMomentosOrdenados() =
        refresh.map { remote.momentos().sortedBy { it.creadoEnMillis } }

    override fun observeTodosComentarios() =
        refresh.map { remote.comentarios().sortedBy { it.creadoEnMillis } }

    override fun observeComentariosByMomentoId(momentoId: String) =
        refresh.map { remote.comentariosDeMomento(momentoId)
            .sortedBy { it.creadoEnMillis } }

    override suspend fun getMomentoById(id: String) = remote.momento(id)

    override suspend fun insertMomento(momento: MomentoEntity) {
        remote.insertMomento(momento)
        refresh.value += 1
    }
    override suspend fun insertMomentoAbort(momento: MomentoEntity) = insertMomento(momento)

    override suspend fun insertComentario(comentario: ComentarioEntity) {
        remote.insertComentario(comentario)
        refresh.value += 1
    }
    override suspend fun insertComentarioAbort(comentario: ComentarioEntity) = insertComentario(comentario)
}
