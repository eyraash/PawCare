package com.example.pawcare.ui.booking

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.pawcare.R
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.Booking
import com.example.pawcare.data.BookingDetail
import com.example.pawcare.util.Session
import java.text.SimpleDateFormat
import java.util.Locale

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

        val btnBack = findViewById<TextView>(R.id.btnBack)
        btnBack.background = shape(Color.WHITE, BORDER, 1, 20)
        btnBack.setOnClickListener { finish() }

        // TEMP untuk test: kalau belum login, guna akaun Aina (id 2). Buang bila dah sambung dengan Login.
        val userId = Session(this).userId.let { if (it == -1) 2 else it }

        // Simpan notifikasi yang dah dibaca (kekal walaupun app ditutup)
        prefs = getSharedPreferences("pawcare_notif_$userId", Context.MODE_PRIVATE)

        findViewById<TextView>(R.id.btnMarkRead).setOnClickListener {
            val keys = all.map { keyOf(it) }.toSet()
            prefs.edit().putStringSet(KEY_READ, keys).apply()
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
            addHeader("UPCOMING")
            upcoming.forEach { addCard(it, keyOf(it) !in read) }
        }
        if (earlier.isNotEmpty()) {
            addHeader("EARLIER")
            earlier.forEach { addCard(it, keyOf(it) !in read) }
        }
    }

    private fun addHeader(text: String) {
        llList.addView(TextView(this).apply {
            this.text = text
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT_GREY)
            setPadding(pxOf(4), pxOf(8), 0, pxOf(8))
        })
    }

    private fun addCard(b: BookingDetail, unread: Boolean) {
        val (icon, title, message) = describe(b)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            setPadding(pxOf(14), pxOf(14), pxOf(14), pxOf(14))
            background = if (unread) shape(PURPLE_LIGHT, BORDER, 1, 16)
            else shape(Color.WHITE, BORDER, 1, 16)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.bottomMargin = pxOf(10) }
            setOnClickListener {
                // Tekan satu kad = tanda dibaca
                val set = (prefs.getStringSet(KEY_READ, emptySet()) ?: emptySet()).toMutableSet()
                set.add(keyOf(b))
                prefs.edit().putStringSet(KEY_READ, set).apply()
                render()
            }
        }

        // Ikon dalam bulatan
        card.addView(TextView(this).apply {
            text = icon
            textSize = 18f
            gravity = Gravity.CENTER
            background = shape(Color.WHITE, radiusDp = 20, oval = true)
            layoutParams = LinearLayout.LayoutParams(pxOf(40), pxOf(40))
        })

        // Tajuk + mesej
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                .also { it.marginStart = pxOf(12) }
        }
        texts.addView(TextView(this).apply {
            text = title
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT_DARK)
        })
        texts.addView(TextView(this).apply {
            text = message
            textSize = 12f
            setTextColor(TEXT_GREY)
            setPadding(0, pxOf(2), 0, 0)
        })
        card.addView(texts)

        // Titik ungu untuk yang belum dibaca
        if (unread) {
            card.addView(View(this).apply {
                background = shape(PURPLE, radiusDp = 4, oval = true)
                layoutParams = LinearLayout.LayoutParams(pxOf(8), pxOf(8)).also {
                    it.topMargin = pxOf(6)
                    it.marginStart = pxOf(8)
                }
            })
        }

        llList.addView(card)
    }

    /** Tentukan ikon, tajuk dan mesej ikut status booking. */
    private fun describe(b: BookingDetail): Triple<String, String, String> {
        val what = "${b.petName}'s ${b.serviceName}"
        val whenText = "${prettyDate(b.date)}, ${prettyTime(b.time)}"
        return when (b.status) {
            Booking.PENDING -> Triple("⏳", "Booking received", "$what on $whenText is waiting for approval.")
            Booking.CONFIRMED -> Triple("✅", "Booking approved", "$what on $whenText is confirmed. See you soon!")
            Booking.DONE -> Triple("⭐", "Visit completed", "$what is done. Hope ${b.petName} enjoyed it!")
            Booking.CANCELLED -> Triple("❌", "Booking cancelled", "$what on $whenText was cancelled.")
            else -> Triple("⚠️", "Booking not accepted", "Sorry, $what on $whenText could not be accepted.")
        }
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