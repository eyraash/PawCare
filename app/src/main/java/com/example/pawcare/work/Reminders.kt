package com.example.pawcare.work

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * BACKGROUND TASK – semua jadual WorkManager dalam satu tempat.
 *
 *  A) Peringatan booking (user): notifikasi 1 jam sebelum waktu booking.
 *  B) Semakan harian (admin): batalkan booking Pending yang dah lepas tarikh
 *     dan beritahu admin berapa booking masih menunggu kelulusan.
 *
 * WorkManager jalankan kerja ni walaupun app ditutup atau telefon di-restart.
 */
object Reminders {

    private const val REMINDER_PREFIX = "booking_reminder_"
    private const val DAILY_CHECK = "admin_daily_check"
    private const val CHECK_NOW = "admin_check_now"
    private val ONE_HOUR = TimeUnit.HOURS.toMillis(1)

    // ---------------- A) Peringatan booking ----------------

    /** Jadualkan notifikasi 1 jam sebelum booking. Panggil selepas booking dibuat / ditukar masa. */
    fun scheduleBookingReminder(context: Context, bookingId: Int, date: String, time: String) {
        val start = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse("$date $time") ?: return
        val now = System.currentTimeMillis()
        if (start.time <= now) return                       // booking dah lepas – tiada peringatan

        // Kalau booking kurang dari 1 jam lagi, terus hantar peringatan sekarang
        val delay = (start.time - ONE_HOUR - now).coerceAtLeast(0L)

        val request = OneTimeWorkRequestBuilder<BookingReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    BookingReminderWorker.KEY_BOOKING_ID to bookingId,
                    BookingReminderWorker.KEY_DATE to date,
                    BookingReminderWorker.KEY_TIME to time
                )
            )
            .addTag("booking_reminder")
            .build()

        // REPLACE: kalau booking yang sama ditukar masa, jadual lama diganti
        WorkManager.getInstance(context)
            .enqueueUniqueWork(REMINDER_PREFIX + bookingId, ExistingWorkPolicy.REPLACE, request)
    }

    /** Batalkan peringatan (contoh: user cancel booking). */
    fun cancelBookingReminder(context: Context, bookingId: Int) {
        WorkManager.getInstance(context).cancelUniqueWork(REMINDER_PREFIX + bookingId)
    }

    // ---------------- B) Semakan harian admin ----------------

    /** Jadual berulang setiap hari. KEEP = tak buat duplikat bila app dibuka banyak kali. */
    fun scheduleDailyCheck(context: Context) {
        val request = PeriodicWorkRequestBuilder<AdminDailyWorker>(1, TimeUnit.DAYS)
            .addTag("admin_daily")
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(DAILY_CHECK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Dah jalan semakan sejak app dibuka? (supaya tak berbunyi setiap kali buka Dashboard) */
    @Volatile private var checkedThisLaunch = false

    /**
     * Jalankan semakan SEKALI setiap kali app dibuka (bila admin buka Dashboard) – senang untuk demo.
     * Buka Dashboard kali kedua, ketiga… tak akan jalan semula.
     */
    fun runCheckNow(context: Context) {
        if (checkedThisLaunch) return
        checkedThisLaunch = true
        val request = OneTimeWorkRequestBuilder<AdminDailyWorker>().build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(CHECK_NOW, ExistingWorkPolicy.REPLACE, request)
    }
}
