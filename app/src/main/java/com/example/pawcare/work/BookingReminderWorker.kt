package com.example.pawcare.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.Booking
import com.example.pawcare.ui.booking.NotifyHelper
import com.example.pawcare.util.DateUtil
import com.example.pawcare.util.Session

/**
 * BACKGROUND TASK (A) – berjalan di background thread 1 jam sebelum booking.
 * Semak database dulu: hanya hantar notifikasi kalau booking masih aktif
 * dan tarikh/masa tak berubah.
 */
class BookingReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val bookingId = inputData.getInt(KEY_BOOKING_ID, -1)
        val date = inputData.getString(KEY_DATE) ?: return Result.failure()
        val time = inputData.getString(KEY_TIME) ?: return Result.failure()
        if (bookingId == -1) return Result.failure()

        // User boleh matikan "Booking reminders" dalam Profile
        if (!Session(applicationContext).bookingReminders) return Result.success()

        val db = AppDatabase.get(applicationContext)
        val booking = db.bookingDao().getBooking(bookingId) ?: return Result.success()

        val stillActive = booking.status == Booking.PENDING || booking.status == Booking.CONFIRMED
        val sameSlot = booking.date == date && booking.time == time
        if (!stillActive || !sameSlot) return Result.success()

        val pet = db.petDao().getOwnedPet(booking.petId, booking.userId)
        val service = db.serviceDao().getById(booking.serviceId)
        val petName = pet?.name ?: "Your pet"
        val serviceName = service?.name ?: "appointment"

        NotifyHelper.show(
            applicationContext,
            "Reminder: $petName's visit in 1 hour",
            "$petName's $serviceName is at ${DateUtil.timeLabel(time)} today. See you soon!"
        )
        return Result.success()
    }

    companion object {
        const val KEY_BOOKING_ID = "booking_id"
        const val KEY_DATE = "date"
        const val KEY_TIME = "time"
    }
}
