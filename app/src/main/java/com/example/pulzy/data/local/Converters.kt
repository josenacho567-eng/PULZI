package com.example.pulzy.data.local

import androidx.room.TypeConverter
import com.example.pulzy.model.Attendance
import com.example.pulzy.model.ConnectionStatus
import com.example.pulzy.model.InviteStatus
import com.example.pulzy.model.PaymentStatus
import com.example.pulzy.model.ReservationStatus
import com.example.pulzy.model.VenueRole
import com.example.pulzy.model.VerificationStatus
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date

/**
 * Conversores de tipo para Room para adaptar tipos complejos a tipos primitivos almacenables en SQLite.
 */
class Converters {

    @TypeConverter
    fun fromTimestamp(value: Long?): Date? {
        return value?.let { Date(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? {
        return date?.time
    }

    @TypeConverter
    fun fromLocalDateTime(value: Long?): LocalDateTime? {
        return value?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDateTime()
        }
    }

    @TypeConverter
    fun localDateTimeToTimestamp(dateTime: LocalDateTime?): Long? {
        return dateTime?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli()
    }

    @TypeConverter
    fun fromVerificationStatus(status: VerificationStatus?): String? {
        return status?.name
    }

    @TypeConverter
    fun toVerificationStatus(value: String?): VerificationStatus {
        return value?.let {
            try { VerificationStatus.valueOf(it) } catch (_: Exception) { VerificationStatus.NONE }
        } ?: VerificationStatus.NONE
    }

    @TypeConverter
    fun fromVenueRole(role: VenueRole?): String? {
        return role?.name
    }

    @TypeConverter
    fun toVenueRole(value: String?): VenueRole {
        return value?.let {
            try { VenueRole.valueOf(it) } catch (_: Exception) { VenueRole.MANAGER }
        } ?: VenueRole.MANAGER
    }

    @TypeConverter
    fun fromAttendance(attendance: Attendance?): String? {
        return attendance?.name
    }

    @TypeConverter
    fun toAttendance(value: String?): Attendance {
        return value?.let {
            try { Attendance.valueOf(it) } catch (_: Exception) { Attendance.INVITED }
        } ?: Attendance.INVITED
    }

    @TypeConverter
    fun fromReservationStatus(status: ReservationStatus?): String? {
        return status?.name
    }

    @TypeConverter
    fun toReservationStatus(value: String?): ReservationStatus {
        return value?.let {
            try { ReservationStatus.valueOf(it) } catch (_: Exception) { ReservationStatus.PENDING }
        } ?: ReservationStatus.PENDING
    }

    @TypeConverter
    fun fromPaymentStatus(status: PaymentStatus?): String? {
        return status?.name
    }

    @TypeConverter
    fun toPaymentStatus(value: String?): PaymentStatus {
        return value?.let {
            try { PaymentStatus.valueOf(it) } catch (_: Exception) { PaymentStatus.REGISTERED }
        } ?: PaymentStatus.REGISTERED
    }

    @TypeConverter
    fun fromInviteStatus(status: InviteStatus?): String? {
        return status?.name
    }

    @TypeConverter
    fun toInviteStatus(value: String?): InviteStatus {
        return value?.let {
            try { InviteStatus.valueOf(it) } catch (_: Exception) { InviteStatus.PENDING }
        } ?: InviteStatus.PENDING
    }

    @TypeConverter
    fun fromConnectionStatus(status: ConnectionStatus?): String? {
        return status?.name
    }

    @TypeConverter
    fun toConnectionStatus(value: String?): ConnectionStatus {
        return value?.let {
            try { ConnectionStatus.valueOf(it) } catch (_: Exception) { ConnectionStatus.PENDING }
        } ?: ConnectionStatus.PENDING
    }
}
