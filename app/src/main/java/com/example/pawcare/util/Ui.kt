package com.example.pawcare.util

import android.content.res.ColorStateList
import android.view.View
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pawcare.R
import com.example.pawcare.data.Booking
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Elak kandungan tertutup oleh status bar / navigation bar (Android 15+). */
fun View.padForSystemBars() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
        insets
    }
}

fun View.tint(@ColorRes color: Int) {
    backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, color))
}

fun TextView.textColor(@ColorRes color: Int) {
    setTextColor(ContextCompat.getColor(context, color))
}

/** Warna label status tempahan. */
fun TextView.showStatus(status: String) {
    val (bg, fg) = when (status) {
        Booking.PENDING -> R.color.orange_bg to R.color.orange
        Booking.CONFIRMED -> R.color.lavender to R.color.purple_text
        Booking.DONE -> R.color.green_bg to R.color.green
        else -> R.color.red_bg to R.color.red
    }
    text = status
    tint(bg)
    textColor(fg)
}

object DateUtil {
    /** Slot masa yang dibuka setiap hari (format 24 jam). */
    val SLOT_TIMES = listOf("09:00", "10:00", "11:00", "12:00", "14:00", "15:00", "16:00", "17:00", "18:00")

    private const val ISO = "yyyy-MM-dd"

    private fun fmt(pattern: String) = SimpleDateFormat(pattern, Locale.ENGLISH)

    fun today(): String = fmt(ISO).format(Date())

    fun nextDays(count: Int): List<String> {
        val cal = Calendar.getInstance()
        return List(count) { i ->
            if (i > 0) cal.add(Calendar.DAY_OF_MONTH, 1)
            fmt(ISO).format(cal.time)
        }
    }

    private fun parse(date: String): Date = fmt(ISO).parse(date) ?: Date()

    fun dayShort(date: String): String = fmt("EEE").format(parse(date))          // Sat
    fun dayNumber(date: String): String = fmt("d").format(parse(date))           // 28
    fun pretty(date: String): String = fmt("EEE d MMM").format(parse(date))      // Sat 28 Nov
    fun headerToday(): String = fmt("EEEE, d MMM yyyy").format(Date())          // Tuesday, 24 Nov 2026

    /** "14:00" -> "2:00 PM" */
    fun timeLabel(time: String): String {
        val parts = time.split(":")
        val h = parts[0].toInt()
        val m = parts.getOrNull(1)?.toInt() ?: 0
        val h12 = if (h % 12 == 0) 12 else h % 12
        val ampm = if (h < 12) "AM" else "PM"
        return String.format(Locale.ENGLISH, "%d:%02d %s", h12, m, ampm)
    }

    fun money(value: Double): String =
        if (value % 1.0 == 0.0) "RM${value.toInt()}" else String.format(Locale.ENGLISH, "RM%.2f", value)
}
