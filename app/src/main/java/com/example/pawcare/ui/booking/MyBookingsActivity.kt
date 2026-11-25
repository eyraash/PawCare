package com.example.pawcare.ui.booking

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.pawcare.R
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.Booking
import com.example.pawcare.data.BookingDetail
import com.example.pawcare.util.Session
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class MyBookingsActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SHOW_HISTORY = "show_booking_history"
        const val EXTRA_FOCUS_BOOKING = "focus_booking"
    }

    private var focusBookingId = -1
    private lateinit var llList: LinearLayout
    private lateinit var tvEmpty: TextView
    private lateinit var tabViews: List<TextView>

    private var all: List<BookingDetail> = emptyList()
    private var currentTab = 0   // 0 = Upcoming, 1 = Completed, 2 = Cancelled

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_bookings)
        if (intent.getBooleanExtra(EXTRA_SHOW_HISTORY, false)) currentTab = 1
        focusBookingId = intent.getIntExtra(EXTRA_FOCUS_BOOKING, -1)

        llList = findViewById(R.id.llList)
        tvEmpty = findViewById(R.id.tvEmpty)
        tabViews = listOf(
            findViewById<TextView>(R.id.tabUpcoming),
            findViewById<TextView>(R.id.tabCompleted),
            findViewById<TextView>(R.id.tabCancelled)
        )

        val btnBack = findViewById<TextView>(R.id.btnBack)
        btnBack.background = shape(Color.WHITE, BORDER, 1, 20)
        btnBack.setOnClickListener { finish() }

        findViewById<View>(R.id.llTabs).background = shape(PURPLE_LIGHT, radiusDp = 14)
        tabViews.forEachIndexed { index, tv ->
            tv.setOnClickListener {
                currentTab = index
                render()
            }
        }

        // TEMP untuk test: kalau belum login, guna akaun Aina (id 2). Buang bila dah sambung dengan Login.
        val userId = Session(this).userId.let { if (it == -1) 2 else it }

        AppDatabase.get(this).bookingDao().getByUser(userId).observe(this) { list ->
            all = list
            render()
        }
    }

    private fun render() {
        // Gaya tab
        tabViews.forEachIndexed { index, tv ->
            val on = index == currentTab
            tv.background = if (on) shape(Color.WHITE, radiusDp = 10) else shape(Color.TRANSPARENT, radiusDp = 10)
            tv.setTextColor(if (on) PURPLE else TEXT_GREY)
        }

        // Tapis ikut tab
        val filtered = when (currentTab) {
            0 -> all.filter { it.status == Booking.PENDING || it.status == Booking.CONFIRMED }
                .sortedWith(compareBy({ it.date }, { it.time }))
            1 -> all.filter { it.status == Booking.DONE }
            else -> all.filter { it.status == Booking.CANCELLED || it.status == Booking.REJECTED }
        }

        llList.removeAllViews()
        tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        filtered.forEach {
            addCard(it, showCancel = currentTab == 0)
            if (it.bookingId == focusBookingId) {
                val card = llList.getChildAt(llList.childCount - 1)
                card.post { card.requestRectangleOnScreen(android.graphics.Rect(0, 0, card.width, card.height)) }
                focusBookingId = -1
            }
        }
    }

    private fun addCard(b: BookingDetail, showCancel: Boolean) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pxOf(16), pxOf(16), pxOf(16), pxOf(16))
            background = shape(Color.WHITE, BORDER, 1, 16)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.bottomMargin = pxOf(12) }
        }

        // Baris atas: nama servis + chip status
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val name = TextView(this).apply {
            text = b.serviceName
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(TEXT_DARK)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val (chipBg, chipFg) = statusColors(b.status)
        val chip = TextView(this).apply {
            text = b.status
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(chipFg)
            setPadding(pxOf(10), pxOf(4), pxOf(10), pxOf(4))
            background = shape(chipBg, radiusDp = 10)
        }
        top.addView(name)
        top.addView(chip)
        card.addView(top)

        // Pet + harga
        card.addView(TextView(this).apply {
            text = "${b.petName} · RM${b.price.toInt()}"
            textSize = 12f
            setTextColor(TEXT_GREY)
            setPadding(0, pxOf(2), 0, 0)
        })

        // Tarikh + masa
        card.addView(TextView(this).apply {
            text = "📅 ${prettyDate(b.date)}   🕒 ${prettyTime(b.time)}"
            textSize = 13f
            setTextColor(TEXT_DARK)
            setPadding(0, pxOf(10), 0, 0)
        })

        // Butang Cancel (hanya untuk tab Upcoming)
        if (showCancel) {
            card.addView(TextView(this).apply {
                text = "Cancel"
                gravity = Gravity.CENTER
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(PURPLE)
                background = shape(Color.WHITE, PURPLE, 1, 12)
                setPadding(0, pxOf(12), 0, pxOf(12))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).also { it.topMargin = pxOf(14) }
                setOnClickListener { confirmCancel(b) }
            })
        }

        llList.addView(card)
    }

    private fun confirmCancel(b: BookingDetail) {
        AlertDialog.Builder(this)
            .setTitle("Cancel booking?")
            .setMessage("${b.serviceName} for ${b.petName} on ${prettyDate(b.date)}, ${prettyTime(b.time)}")
            .setPositiveButton("Yes, cancel") { _, _ ->
                lifecycleScope.launch {
                    AppDatabase.get(this@MyBookingsActivity)
                        .bookingDao().updateStatus(b.bookingId, Booking.CANCELLED)

                    NotifyHelper.show(
                        this@MyBookingsActivity,
                        "Booking cancelled",
                        "${b.petName}'s ${b.serviceName} on ${prettyDate(b.date)} was cancelled."
                    )
                }
            }
            .setNegativeButton("Keep it", null)
            .show()
    }

    /** Warna chip: (latar, teks). */
    private fun statusColors(status: String): Pair<Int, Int> = when (status) {
        Booking.PENDING -> Color.parseColor("#FFF1DC") to Color.parseColor("#B86E00")
        Booking.CONFIRMED -> Color.parseColor("#E1F5E8") to Color.parseColor("#1E8A4C")
        Booking.DONE -> PURPLE_LIGHT to PURPLE
        else -> Color.parseColor("#FBE4E4") to Color.parseColor("#C0392B")
    }

    private fun prettyDate(date: String): String {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date) ?: return date
        return SimpleDateFormat("EEE, d MMM", Locale.ENGLISH).format(parsed)
    }

    private fun prettyTime(time: String): String {
        val parsed = SimpleDateFormat("HH:mm", Locale.US).parse(time) ?: return time
        return SimpleDateFormat("h:mm a", Locale.ENGLISH).format(parsed)
    }
}