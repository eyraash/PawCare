package com.example.pawcare.ui.booking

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

/** Tunjuk popup notifikasi sistem. Panggil: NotifyHelper.show(context, "Tajuk", "Mesej") */
object NotifyHelper {

    private const val CHANNEL_ID = "pawcare_bookings"

    fun show(context: Context, title: String, message: String) {
        // Android 13+ perlukan kebenaran pengguna
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Android 8+ perlukan "channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Bookings", NotificationManager.IMPORTANCE_HIGH)
            )
        }

        // Tekan notifikasi = buka skrin Notifications
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, NotificationsActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()

        nm.notify(System.currentTimeMillis().toInt(), n)
    }
}