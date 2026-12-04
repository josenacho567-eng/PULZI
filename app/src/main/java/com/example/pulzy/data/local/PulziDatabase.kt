package com.example.pulzy.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.pulzy.data.local.dao.BookingDao
import com.example.pulzy.data.local.dao.EventDao
import com.example.pulzy.data.local.dao.PaymentDao
import com.example.pulzy.data.local.dao.SocialDao
import com.example.pulzy.data.local.dao.UserDao
import com.example.pulzy.data.local.dao.VenueDao
import com.example.pulzy.data.local.entities.AccesoEstablecimientoEntity
import com.example.pulzy.data.local.entities.ComentarioEntity
import com.example.pulzy.data.local.entities.ComprobanteEntity
import com.example.pulzy.data.local.entities.ConexionEntity
import com.example.pulzy.data.local.entities.CredencialEntity
import com.example.pulzy.data.local.entities.EstablecimientoEntity
import com.example.pulzy.data.local.entities.EventoEntity
import com.example.pulzy.data.local.entities.EventoGuardadoEntity
import com.example.pulzy.data.local.entities.GrupoEntity
import com.example.pulzy.data.local.entities.GrupoMiembroEntity
import com.example.pulzy.data.local.entities.InvitacionGrupoEntity
import com.example.pulzy.data.local.entities.MensajeEntity
import com.example.pulzy.data.local.entities.MomentoEntity
import com.example.pulzy.data.local.entities.PagoEntity
import com.example.pulzy.data.local.entities.PlanEntity
import com.example.pulzy.data.local.entities.PlanParticipanteEntity
import com.example.pulzy.data.local.entities.ReservaEntity
import com.example.pulzy.data.local.entities.ReservaParticipanteEntity
import com.example.pulzy.data.local.entities.TemaEntity
import com.example.pulzy.data.local.entities.UsuarioEntity
import com.example.pulzy.data.local.entities.UsuarioTemaEntity
import com.example.pulzy.data.local.entities.VerificacionEntity
import com.example.pulzy.data.local.mappers.toEntity
import com.example.pulzy.model.DemoEvents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        UsuarioEntity::class,
        CredencialEntity::class,
        VerificacionEntity::class,
        TemaEntity::class,
        UsuarioTemaEntity::class,
        EstablecimientoEntity::class,
        AccesoEstablecimientoEntity::class,
        EventoEntity::class,
        EventoGuardadoEntity::class,
        PlanEntity::class,
        PlanParticipanteEntity::class,
        ReservaEntity::class,
        ReservaParticipanteEntity::class,
        PagoEntity::class,
        ComprobanteEntity::class,
        GrupoEntity::class,
        GrupoMiembroEntity::class,
        InvitacionGrupoEntity::class,
        ConexionEntity::class,
        MensajeEntity::class,
        MomentoEntity::class,
        ComentarioEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class PulziDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun venueDao(): VenueDao
    abstract fun eventDao(): EventDao
    abstract fun bookingDao(): BookingDao
    abstract fun paymentDao(): PaymentDao
    abstract fun socialDao(): SocialDao

    private val transaccionMutex = Mutex()

    suspend fun <T> ejecutarEnTransaccion(bloque: suspend () -> T): T {
        return transaccionMutex.withLock {
            withTransaction {
                bloque()
            }
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: PulziDatabase? = null

        fun getInstance(context: Context): PulziDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PulziDatabase::class.java,
                    "pulzi_database.db"
                )
                    .addCallback(DatabaseCallback())
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private class DatabaseCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        seedDatabase(database)
                    }
                }
            }

            private suspend fun seedDatabase(db: PulziDatabase) {
                val temasIniciales = listOf(
                    "Música", "Cultura", "Comunidad", "Deportes", "Fiesta", "Gastronomía", "Teatro"
                ).map { TemaEntity(nombre = it) }

                db.userDao().insertTemas(temasIniciales)

                val temasInsertados = db.userDao().getTodosTemas().associateBy { it.nombre.lowercase() }

                val eventosIniciales = DemoEvents.list.map { demoEvent ->
                    val temaObj = temasInsertados[demoEvent.topic.lowercase()]
                    demoEvent.toEntity(temaId = temaObj?.id)
                }

                db.eventDao().insertEventos(eventosIniciales)
            }
        }
    }
}
