package com.example.pawcare.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.User
import com.example.pawcare.ui.admin.AdminBookingsActivity
import com.example.pawcare.util.DateUtil
import com.example.pawcare.util.Session

/**
 * BACKGROUND TASK (B) – semakan harian untuk admin (berjalan sendiri setiap hari).
 *  1. Booking "Pending" yang tarikhnya dah lepas → tukar jadi "Cancelled".
 *  2. Kalau ada booking masih menunggu kelulusan → notifikasi kepada admin.
 */
class AdminDailyWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val dao = AppDatabase.get(applicationContext).bookingDao()

        val expired = dao.cancelExpiredPending(DateUtil.today())
        val pending = dao.countPendingNow()

        // Notifikasi hanya untuk admin yang sedang login di telefon ini
        val session = Session(applicationContext)
        if (session.role == User.ROLE_ADMIN && (pending > 0 || expired > 0)) {
            val lines = mutableListOf<String>()
            if (pending > 0) lines += "$pending booking${if (pending > 1) "s" else ""} waiting for your approval."
            if (expired > 0) lines += "$expired expired request${if (expired > 1) "s were" else " was"} auto-cancelled."
            notifyAdmin("PawCare daily check", lines.joinToString(" "))
        }
        return Result.success()
    }

    private fun notifyAdmin(title: String, message: String) {
        val ctx = applicationContext
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Admin updates", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        // Tekan notifikasi = buka skrin Bookings admin
        val open = PendingIntent.getActivity(
            ctx, 1,
            Intent(ctx, AdminBookingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)   // keluar sebagai popup
            .setOnlyAlertOnce(true)                          // kemas kini tak berbunyi lagi
            .setContentIntent(open)
            .build()
        nm.notify(NOTIFICATION_ID, n)
    }

    companion object {
        private const val CHANNEL_ID = "pawcare_admin_v2"   // channel baru (tahap HIGH)
        private const val NOTIFICATION_ID = 4001
    }
}
