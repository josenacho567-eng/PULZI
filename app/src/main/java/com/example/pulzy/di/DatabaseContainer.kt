package com.example.pulzy.di

import android.content.Context
import com.example.pulzy.data.AuthRepository
import com.example.pulzy.data.BookingRepository
import com.example.pulzy.data.EventRepository
import com.example.pulzy.data.PaymentRepository
import com.example.pulzy.data.SocialRepository
import com.example.pulzy.data.local.PulziDatabase
import com.example.pulzy.data.local.SessionDataStore
import com.example.pulzy.data.local.dao.BookingDao
import com.example.pulzy.data.local.dao.EventDao
import com.example.pulzy.data.local.dao.PaymentDao
import com.example.pulzy.data.local.dao.SocialDao
import com.example.pulzy.data.local.dao.UserDao
import com.example.pulzy.data.local.dao.VenueDao
import com.example.pulzy.data.repository.FirebaseAuthRepository
import com.example.pulzy.data.repository.RoomBookingRepository
import com.example.pulzy.data.repository.RoomEventRepository
import com.example.pulzy.data.repository.RoomPaymentRepository
import com.example.pulzy.data.repository.RoomSocialRepository

/**
 * Contenedor de inyección manual (Composition Root) para la base de datos local Room,
 * sus DAOs, la sesión y los repositorios persistentes.
 */
object DatabaseContainer {

    fun database(context: Context): PulziDatabase {
        return PulziDatabase.getInstance(context)
    }

    fun sessionDataStore(context: Context): SessionDataStore {
        return SessionDataStore(context.applicationContext)
    }

    private val cloud by lazy { com.example.pulzy.data.remote.SqliteCloudDataSource() }
    private var hybridUser: UserDao? = null
    private var hybridEvent: EventDao? = null
    private var hybridVenue: VenueDao? = null
    private var hybridSocial: SocialDao? = null

    @Synchronized
    fun userDao(context: Context): UserDao = hybridUser
        ?: com.example.pulzy.data.remote.HybridUserDao(database(context), cloud)
            .also { hybridUser = it }
    @Synchronized
    fun venueDao(context: Context): VenueDao = hybridVenue
        ?: com.example.pulzy.data.remote.HybridVenueDao(database(context), cloud)
            .also { hybridVenue = it }
    @Synchronized
    fun eventDao(context: Context): EventDao = hybridEvent
        ?: com.example.pulzy.data.remote.HybridEventDao(database(context), cloud)
            .also { hybridEvent = it }
    fun bookingDao(context: Context): BookingDao = database(context).bookingDao()
    fun paymentDao(context: Context): PaymentDao = database(context).paymentDao()
    @Synchronized
    fun socialDao(context: Context): SocialDao = hybridSocial
        ?: com.example.pulzy.data.remote.HybridSocialDao(database(context).socialDao(), cloud)
            .also { hybridSocial = it }

    private val remoteChat by lazy {
        com.example.pulzy.data.repository.RemoteConnectionChatRepository(cloud)
    }

    fun connectionChatRepository(): com.example.pulzy.data.ConnectionChatRepository = remoteChat

    private var auth: AuthRepository? = null

    @Synchronized
    fun authRepository(context: Context): AuthRepository = auth
        ?: FirebaseAuthRepository(userDao(context), sessionDataStore(context))
            .also { auth = it }

    fun eventRepository(context: Context): EventRepository {
        return RoomEventRepository(eventDao(context), venueDao(context), userDao(context))
    }

    fun bookingRepository(context: Context): BookingRepository {
        return RoomBookingRepository(database(context), eventDao = eventDao(context), userDao = userDao(context), cloud = cloud)
    }

    fun paymentRepository(context: Context): PaymentRepository {
        return RoomPaymentRepository(database(context), cloud = cloud)
    }

    fun socialRepository(context: Context): SocialRepository {
        return RoomSocialRepository(database(context), socialDao = socialDao(context), userDao = userDao(context), cloud = cloud)
    }
}
