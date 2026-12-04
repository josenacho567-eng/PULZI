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
import com.example.pulzy.data.repository.RoomAuthRepository
import com.example.pulzy.data.repository.RoomBookingRepository
import com.example.pulzy.data.repository.RoomEventRepository
import com.example.pulzy.data.repository.RoomPaymentRepository
import com.example.pulzy.data.repository.RoomSocialRepository

/**
 * Contenedor de inyección manual (Composition Root) para la base de datos local Room
 * y los repositorios respaldados por persistencia local.
 */
object DatabaseContainer {

    fun database(context: Context): PulziDatabase {
        return PulziDatabase.getInstance(context)
    }

    fun sessionDataStore(context: Context): SessionDataStore {
        return SessionDataStore(context.applicationContext)
    }

    fun userDao(context: Context): UserDao = database(context).userDao()
    fun venueDao(context: Context): VenueDao = database(context).venueDao()
    fun eventDao(context: Context): EventDao = database(context).eventDao()
    fun bookingDao(context: Context): BookingDao = database(context).bookingDao()
    fun paymentDao(context: Context): PaymentDao = database(context).paymentDao()
    fun socialDao(context: Context): SocialDao = database(context).socialDao()

    fun authRepository(context: Context): AuthRepository {
        return RoomAuthRepository(userDao(context), sessionDataStore(context))
    }

    fun eventRepository(context: Context): EventRepository {
        return RoomEventRepository(eventDao(context), venueDao(context), userDao(context))
    }

    fun bookingRepository(context: Context): BookingRepository {
        return RoomBookingRepository(database(context))
    }

    fun paymentRepository(context: Context): PaymentRepository {
        return RoomPaymentRepository(database(context))
    }

    fun socialRepository(context: Context): SocialRepository {
        return RoomSocialRepository(database(context))
    }
}
