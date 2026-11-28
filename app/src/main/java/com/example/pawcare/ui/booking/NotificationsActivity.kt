package com.example.pawcare.ui.booking

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.pawcare.R
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.Booking
import com.example.pawcare.data.BookingDetail
import com.example.pawcare.util.Session
import com.example.pawcare.util.Sound
import java.text.SimpleDateFormat
import java.util.Locale

/** Notifications – ikut mockup V3. */
class NotificationsActivity : AppCompatActivity() {

    private lateinit var llList: LinearLayout
    private lateinit var tvEmpty: TextView
    private lateinit var prefs: android.content.SharedPreferences

    private var all: List<BookingDetail> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)

        llList = findViewById(R.id.llList)
        tvEmpty = findViewById(R.id.tvEmpty)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.main).applyNunito()

        // TEMP untuk test: kalau belum login, guna akaun Aina (id 2). Buang bila dah sambung dengan Login.
        val userId = Session(this).userId.let { if (it == -1) 2 else it }

        // Simpan notifikasi yang dah dibaca (kekal walaupun app ditutup)
        prefs = getSharedPreferences("pawcare_notif_$userId", Context.MODE_PRIVATE)

        findViewById<TextView>(R.id.btnMarkRead).setOnClickListener {
            val keys = all.map { keyOf(it) }.toSet()
            prefs.edit().putStringSet(KEY_READ, keys).apply()
            Sound.tap(this)
            render()
        }

        AppDatabase.get(this).bookingDao().getByUser(userId).observe(this) { list ->
            all = list
            render()
        }
    }

    /** Satu notifikasi dikenali dengan id booking + statusnya. Status bertukar = notifikasi baru. */
    private fun keyOf(b: BookingDetail) = "${b.bookingId}:${b.status}"

    private fun render() {
        val read = prefs.getStringSet(KEY_READ, emptySet()) ?: emptySet()

        llList.removeAllViews()
        tvEmpty.visibility = if (all.isEmpty()) View.VISIBLE else View.GONE

        val upcoming = all.filter { it.status == Booking.PENDING || it.status == Booking.CONFIRMED }
        val earlier = all.filter { it.status != Booking.PENDING && it.status != Booking.CONFIRMED }

        if (upcoming.isNotEmpty()) {
            addHeader("Upcoming")
            upcoming.forEach { addCard(it, keyOf(it) !in read) }
        }
        if (earlier.isNotEmpty()) {
            addHeader("Earlier")
            earlier.forEach { addCard(it, keyOf(it) !in read) }
        }
    }

    private fun addHeader(text: String) {
        llList.addView(TextView(this).apply {
            this.text = text
            textSize = 13f
            letterSpacing = 0.04f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT_GREY)
            setPadding(0, pxOf(10), 0, pxOf(10))
            applyNunito()
        })
    }

    private fun addCard(b: BookingDetail, unread: Boolean) {
        val n = describe(b)
        val card = layoutInflater.inflate(R.layout.item_notification, llList, false)

        // Kad: belum dibaca = lavender, dah dibaca = putih
        card.background = if (unread) shape(Color.parseColor("#F7F4FD"), Color.parseColor("#DCD2F2"), 1.5f, 20)
        else shape(Color.WHITE, CARD_BORDER, 1.5f, 20)

        card.findViewById<View>(R.id.notifIconBox).background = shape(n.iconBg, radiusDp = 14)
        card.findViewById<ImageView>(R.id.ivNotif).apply {
            setImageResource(n.icon)
            imageTintList = ColorStateList.valueOf(n.iconFg)
        }
        card.findViewById<TextView>(R.id.tvNotifTitle).text = n.title
        card.findViewById<TextView>(R.id.tvNotifBody).text = n.body
        card.findViewById<TextView>(R.id.tvNotifTime).text = shortDate(b.date)
        card.findViewById<View>(R.id.vUnread).visibility = if (unread) View.VISIBLE else View.GONE

        card.setOnClickListener {
            // Tekan satu kad = tanda dibaca
            if (unread) Sound.tap(this)
            val set = (prefs.getStringSet(KEY_READ, emptySet()) ?: emptySet()).toMutableSet()
            set.add(keyOf(b))
            prefs.edit().putStringSet(KEY_READ, set).apply()
            render()
        }
        card.applyNunito()
        llList.addView(card)
    }

    private class Notif(val icon: Int, val iconBg: Int, val iconFg: Int, val title: String, val body: String)

    /** Tentukan ikon, tajuk dan mesej ikut status booking. */
    private fun describe(b: BookingDetail): Notif {
        val what = "${b.petName}'s ${b.serviceName}"
        val whenText = "${prettyDate(b.date)} at ${prettyTime(b.time)}"
        fun c(hex: String) = Color.parseColor(hex)
        return when (b.status) {
            Booking.PENDING -> Notif(R.drawable.ic_clock, c("#EDE7F8"), c("#5B47A8"),
                "Booking received", "$what on $whenText is waiting for approval.")
            Booking.CONFIRMED -> Notif(R.drawable.ic_check_thick, c("#DFF4E7"), c("#1E6B3A"),
                "Booking approved", "$what on $whenText is confirmed.")
            Booking.DONE -> Notif(R.drawable.ic_star, c("#FFF4CC"), c("#8A6100"),
                "Visit completed", "$what is done. Hope ${b.petName} enjoyed it!")
            Booking.CANCELLED -> Notif(R.drawable.ic_close, c("#FDE4E4"), c("#A12424"),
                "Booking cancelled", "$what on $whenText was cancelled.")
            else -> Notif(R.drawable.ic_close, c("#FDE4E4"), c("#A12424"),
                "Booking not accepted", "Sorry, $what on $whenText could not be accepted.")
        }
    }

    /** "2026-11-28" -> "28 Nov" */
    private fun shortDate(date: String): String {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date) ?: return date
        return SimpleDateFormat("d MMM", Locale.ENGLISH).format(parsed)
    }

    private fun prettyDate(date: String): String {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date) ?: return date
        return SimpleDateFormat("EEE, d MMM", Locale.ENGLISH).format(parsed)
    }

    private fun prettyTime(time: String): String {
        val parsed = SimpleDateFormat("HH:mm", Locale.US).parse(time) ?: return time
        return SimpleDateFormat("h:mm a", Locale.ENGLISH).format(parsed)
    }

    companion object {
        private const val KEY_READ = "read_keys"
    }
}