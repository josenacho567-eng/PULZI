package com.example.pulzy.data.remote

import com.example.pulzy.data.local.PulziDatabase
import com.example.pulzy.data.local.dao.EventDao
import com.example.pulzy.data.local.entities.EventoEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Los eventos visibles y sus cambios se obtienen de SQLite Cloud. */
class HybridEventDao(
    database: PulziDatabase,
    private val remote: SqliteCloudDataSource
) : EventDao by database.eventDao() {
    private val refresh = MutableStateFlow(0)

    override fun observeEventos() = refresh.map { remote.eventos() }

    override suspend fun getEventoById(id: String): EventoEntity? = remote.evento(id)

    override suspend fun insertEvento(evento: EventoEntity) {
        remote.insertEvento(evento)
        refresh.value += 1
    }

    override suspend fun updateEvento(evento: EventoEntity) {
        remote.updateEvento(evento)
        refresh.value += 1
    }
}
