package com.example.pulzy.data.remote

import com.example.pulzy.data.local.PulziDatabase
import com.example.pulzy.data.local.dao.VenueDao
import com.example.pulzy.data.local.entities.AccesoEstablecimientoEntity
import com.example.pulzy.data.local.entities.EstablecimientoEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Puente temporal para mantener los Flow de Room mientras se migran los repositorios. */
class HybridVenueDao(
    private val database: PulziDatabase,
    private val remote: SqliteCloudDataSource
) : VenueDao by database.venueDao() {
    private val local = database.venueDao()
    private val refresh = MutableStateFlow(0)

    override fun observeEstablecimientos() = refresh.map { remote.establecimientos() }

    override suspend fun getEstablecimientoById(id: String): EstablecimientoEntity? =
        local.getEstablecimientoById(id)
            ?: remote.establecimiento(id)?.also { local.insertEstablecimiento(it) }

    override suspend fun insertEstablecimiento(establecimiento: EstablecimientoEntity) {
        remote.insertEstablecimiento(establecimiento)
        local.insertEstablecimiento(establecimiento)
        refresh.value += 1
    }

    override suspend fun insertAcceso(acceso: AccesoEstablecimientoEntity) {
        remote.insertAcceso(acceso)
        local.insertAcceso(acceso)
    }

    override suspend fun getAccesosByEstablecimientoId(establecimientoId: String): List<AccesoEstablecimientoEntity> =
        remote.accesos(establecimientoId)

    override suspend fun getAccesosActivosByUsuarioId(usuarioId: String): List<AccesoEstablecimientoEntity> =
        remote.accesosActivos(usuarioId)
}
