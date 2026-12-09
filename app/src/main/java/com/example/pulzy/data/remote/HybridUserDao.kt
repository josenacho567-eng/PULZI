package com.example.pulzy.data.remote

import com.example.pulzy.data.local.dao.UserDao
import com.example.pulzy.data.local.PulziDatabase
import androidx.room.withTransaction
import com.example.pulzy.data.local.entities.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Adaptador de transición. Room conserva las observaciones y las operaciones aún sin endpoint.
 * Las lecturas locales tienen prioridad para no perder ediciones que la nube aún no puede guardar.
 * Las escrituras remotas se confirman antes de escribir localmente; los errores se propagan.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HybridUserDao(
    private val database: PulziDatabase,
    private val remote: SqliteCloudDataSource
) : UserDao() {
    private val local = database.userDao()
    private val importMutex = Mutex()
    private val savedRefresh = MutableStateFlow(0)

    private suspend fun cacheUser(user: UsuarioEntity?): UsuarioEntity? {
        if (user == null) return null
        return importMutex.withLock {
            local.getUsuarioById(user.id)?.let { return@withLock it }
            // Primero reunir respuestas: un fallo de red no deja una cuenta importada a medias.
            val verification = remote.verificacion(user.id)
            val topics = remote.temas(user.id)
            database.withTransaction {
                local.upsertUsuario(user)
                verification?.let { local.insertVerificacion(it) }
                val existing = local.getTodosTemas().map { it.nombre.lowercase() }.toSet()
                local.insertTemas(topics.distinctBy { it.lowercase() }
                    .filter { it.lowercase() !in existing }.map { TemaEntity(nombre = it) })
                local.updateUsuarioTemas(user.id, topics.toSet())
            }
            user
        }
    }

    override suspend fun getUsuarioById(id: String) =
        local.getUsuarioById(id) ?: cacheUser(remote.usuario(id))
    override suspend fun getUsuarioByCorreo(correo: String) =
        local.getUsuarioByCorreo(correo) ?: cacheUser(remote.usuarioPorCorreo(correo))
    override fun observeUsuarioById(id: String) = local.observeUsuarioById(id)
    override suspend fun registerCompleto(
        usuario: UsuarioEntity,
        credencial: CredencialEntity,
        temas: Set<String>
    ) {
        remote.registrarUsuarioCompleto(usuario, credencial, temas)
        database.withTransaction {
            local.insertUsuario(usuario)
            local.insertCredencial(credencial)
            val known = local.getTodosTemas().map { it.nombre.lowercase() }.toSet()
            local.insertTemas(temas.filter { it.lowercase() !in known }.map { TemaEntity(nombre = it) })
            local.updateUsuarioTemas(usuario.id, temas)
        }
    }

    override suspend fun insertUsuario(usuario: UsuarioEntity) {
        remote.insertUsuario(usuario)
        local.insertUsuario(usuario)
    }
    override suspend fun upsertUsuario(usuario: UsuarioEntity) {
        remote.updateUsuario(usuario)
        local.upsertUsuario(usuario)
    }
    override suspend fun insertCredencial(credencial: CredencialEntity) {
        remote.insertCredencial(credencial)
        local.insertCredencial(credencial)
    }
    override suspend fun getCredencialByUsuarioId(usuarioId: String) =
        local.getCredencialByUsuarioId(usuarioId)
            ?: remote.credencial(usuarioId)?.also { local.insertCredencial(it) }
    override suspend fun insertVerificacion(verificacion: VerificacionEntity) {
        if (local.getVerificacionByUsuarioId(verificacion.usuarioId) == null) {
            remote.insertVerificacion(verificacion)
        } else {
            remote.updateVerificacion(verificacion)
        }
        local.insertVerificacion(verificacion)
    }
    override suspend fun getVerificacionByUsuarioId(usuarioId: String) =
        local.getVerificacionByUsuarioId(usuarioId)
            ?: remote.verificacion(usuarioId)?.also { local.insertVerificacion(it) }
    override fun observeVerificacionByUsuarioId(usuarioId: String) = local.observeVerificacionByUsuarioId(usuarioId)
    override fun observeTemas() = local.observeTemas()
    override suspend fun insertTemas(temas: List<TemaEntity>) {
        remote.insertTemas(temas)
        local.insertTemas(temas)
    }
    override suspend fun getTemasByUsuarioId(usuarioId: String) = local.getTemasByUsuarioId(usuarioId)
    override fun observeTemasByUsuarioId(usuarioId: String) = local.observeTemasByUsuarioId(usuarioId)
    override suspend fun deleteTemasByUsuarioId(usuarioId: String) = local.deleteTemasByUsuarioId(usuarioId)
    override suspend fun insertUsuarioTemas(usuarioTemas: List<UsuarioTemaEntity>) = local.insertUsuarioTemas(usuarioTemas)
    override suspend fun updateUsuarioTemas(usuarioId: String, temasNombres: Set<String>) {
        remote.updateUsuarioTemas(usuarioId, temasNombres)
        local.updateUsuarioTemas(usuarioId, temasNombres)
    }
    override suspend fun getTodosTemas() = remote.todosTemas()
    override suspend fun getEventosGuardadosIds(usuarioId: String) = remote.guardados(usuarioId)
    override fun observeEventosGuardadosIds(usuarioId: String) =
        savedRefresh.flatMapLatest {
            remoteSnapshotFlow(emptyList<String>()) { remote.guardados(usuarioId) }
        }
    override fun observeTodosEventosGuardados() = local.observeTodosEventosGuardados()
    override suspend fun insertEventoGuardado(guardado: EventoGuardadoEntity) {
        remote.insertGuardado(guardado)
        savedRefresh.value += 1
    }
    override suspend fun deleteEventoGuardado(usuarioId: String, eventoId: String) {
        remote.deleteGuardado(usuarioId, eventoId)
        savedRefresh.value += 1
    }
}
