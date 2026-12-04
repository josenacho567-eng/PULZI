package com.example.pulzy.di

import android.content.Context
import com.example.pulzy.data.local.PulziDatabase
import com.example.pulzy.data.local.dao.BookingDao
import com.example.pulzy.data.local.dao.EventDao
import com.example.pulzy.data.local.dao.PaymentDao
import com.example.pulzy.data.local.dao.SocialDao
import com.example.pulzy.data.local.dao.UserDao
import com.example.pulzy.data.local.dao.VenueDao

/**
 * Contenedor de inyección manual (Composition Root) para la base de datos local Room.
 */
object DatabaseContainer {

    fun database(context: Context): PulziDatabase {
        return PulziDatabase.getInstance(context)
    }

    fun userDao(context: Context): UserDao = database(context).userDao()
    fun venueDao(context: Context): VenueDao = database(context).venueDao()
    fun eventDao(context: Context): EventDao = database(context).eventDao()
    fun bookingDao(context: Context): BookingDao = database(context).bookingDao()
    fun paymentDao(context: Context): PaymentDao = database(context).paymentDao()
    fun socialDao(context: Context): SocialDao = database(context).socialDao()
}
