package com.example.pawcare.ui.booking

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.pawcare.R
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.Booking
import com.example.pawcare.data.BookingCard
import com.example.pawcare.ui.user.ownerNav
import com.example.pawcare.util.DateUtil
import com.example.pawcare.util.Session
import com.example.pawcare.util.Sound
import com.example.pawcare.util.padForSystemBars
import com.example.pawcare.work.Reminders
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** My Bookings – ikut mockup V3 (skrin 7). */
class MyBookingsActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SHOW_HISTORY = "show_booking_history"
        const val EXTRA_FOCUS_BOOKING = "focus_booking"
    }

    private val db by lazy { AppDatabase.get(this) }
    private var focusBookingId = -1
    private lateinit var llList: LinearLayout
    private lateinit var tvEmpty: TextView
    private lateinit var tabViews: List<TextView>

    private var all: List<BookingCard> = emptyList()
    private var currentTab = 0   // 0 = Upcoming, 1 = Completed, 2 = Cancelled

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_bookings)
        findViewById<View>(R.id.main).padForSystemBars()
        if (intent.getBooleanExtra(EXTRA_SHOW_HISTORY, false)) currentTab = 1
        focusBookingId = intent.getIntExtra(EXTRA_FOCUS_BOOKING, -1)

        llList = findViewById(R.id.llList)
        tvEmpty = findViewById(R.id.tvEmpty)
        tabViews = listOf(
            findViewById(R.id.tabUpcoming),
            findViewById(R.id.tabCompleted),
            findViewById(R.id.tabCancelled)
        )
        tabViews.forEachIndexed { index, tv ->
            tv.setOnClickListener {
                Sound.tap(this)
                currentTab = index
                render()
            }
        }

        ownerNav(R.id.navBookings)
        findViewById<View>(R.id.main).applyNunito()   // font Nunito macam mockup

        val userId = Session(this).userId
        db.bookingDao().getCardsByUser(userId).observe(this) { list ->
            all = list
            render()
        }
    }

    private fun render() {
        // Gaya tab: yang dipilih jadi kotak putih
        tabViews.forEachIndexed { index, tv ->
            val on = index == currentTab
            tv.setBackgroundResource(if (on) R.drawable.bg_mb_tab_on else 0)
            tv.elevation = if (on) pxOf(2).toFloat() else 0f
            tv.setTextColor(Color.parseColor(if (on) "#2E2560" else "#5E5873"))
        }

        val filtered = when (currentTab) {
            0 -> all.filter { it.status == Booking.PENDING || it.status == Booking.CONFIRMED }
            1 -> all.filter { it.status == Booking.DONE }.reversed()
            else -> all.filter { it.status == Booking.CANCELLED || it.status == Booking.REJECTED }.reversed()
        }

        llList.removeAllViews()
        tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        filtered.forEach { b ->
            val card = buildCard(b, upcoming = currentTab == 0)
            llList.addView(card)
            if (b.bookingId == focusBookingId) {
                card.post { card.requestRectangleOnScreen(android.graphics.Rect(0, 0, card.width, card.height)) }
                focusBookingId = -1
            }
        }
    }

    private fun buildCard(b: BookingCard, upcoming: Boolean): View {
        val v = layoutInflater.inflate(R.layout.item_my_booking, llList, false)

        val isCat = b.petType.equals("cat", ignoreCase = true)
        v.findViewById<ImageView>(R.id.ivPet)
            .setImageResource(if (isCat) R.drawable.ic_pet_cat else R.drawable.ic_pet_dog)
        v.findViewById<TextView>(R.id.tvService).text = b.serviceName
        v.findViewById<TextView>(R.id.tvPet).text =
            if (b.petBreed.isBlank()) b.petName else "${b.petName} · ${b.petBreed}"
        v.findViewById<TextView>(R.id.tvDate).text = prettyDate(b.date)
        v.findViewById<TextView>(R.id.tvTime).text = DateUtil.timeLabel(b.time)
        val stopped = b.status == Booking.CANCELLED || b.status == Booking.REJECTED
        v.findViewById<TextView>(R.id.tvPay).text = when {
            stopped && b.paid -> "Paid · refund at counter"
            stopped -> ""
            b.paid -> "Paid · RM${b.price.toInt()} (${b.payMethod})"
            else -> "Pay RM${b.price.toInt()} at counter"
        }

        // Pil status
        val (label, bg, fg) = statusStyle(b.status)
        v.findViewById<TextView>(R.id.tvStatus).apply {
            text = label
            setTextColor(fg)
            background = shape(bg, radiusDp = 999)
        }

        // Kotak peringatan + butang hanya untuk Upcoming
        val reminder = v.findViewById<View>(R.id.rowReminder)
        val actions = v.findViewById<View>(R.id.rowActions)
        reminder.visibility = if (upcoming) View.VISIBLE else View.GONE
        actions.visibility = if (upcoming) View.VISIBLE else View.GONE

        if (upcoming && b.status == Booking.PENDING) {
            // Belum diluluskan: tunjuk mesej menunggu (warna ungu lembut)
            reminder.setBackgroundResource(R.drawable.bg_mb_infobox)
            v.findViewById<ImageView>(R.id.ivReminder).apply {
                setImageResource(R.drawable.ic_clock)
                imageTintList = ColorStateList.valueOf(Color.parseColor("#6750A4"))
            }
            v.findViewById<TextView>(R.id.tvReminder).apply {
                text = "Waiting for clinic approval"
                setTextColor(Color.parseColor("#4A3B8C"))
            }
        }

        v.findViewById<View>(R.id.btnCancel).setOnClickListener { confirmCancel(b) }
        v.findViewById<View>(R.id.btnReschedule).setOnClickListener {
            Sound.tap(this)
            openReschedule(b)
        }
        v.applyNunito()
        return v
    }

    /** (label, warna latar, warna teks) ikut mockup. */
    private fun statusStyle(status: String): Triple<String, Int, Int> = when (status) {
        Booking.CONFIRMED -> Triple("Confirmed", Color.parseColor("#DDF3E4"), Color.parseColor("#1E6B3A"))
        Booking.PENDING -> Triple("Pending", Color.parseColor("#FFF1DC"), Color.parseColor("#B86E00"))
        Booking.DONE -> Triple("Completed", Color.parseColor("#ECE6F7"), Color.parseColor("#4A3B8C"))
        Booking.REJECTED -> Triple("Rejected", Color.parseColor("#FDE4E4"), Color.parseColor("#A12424"))
        else -> Triple("Cancelled", Color.parseColor("#FDE4E4"), Color.parseColor("#A12424"))
    }

    private fun confirmCancel(b: BookingCard) {
        AlertDialog.Builder(this)
            .setTitle("Cancel booking?")
            .setMessage("${b.serviceName} for ${b.petName} on ${prettyDate(b.date)}, ${DateUtil.timeLabel(b.time)}")
            .setPositiveButton("Yes, cancel") { _, _ ->
                lifecycleScope.launch {
                    db.bookingDao().updateStatus(b.bookingId, Booking.CANCELLED)
                    Reminders.cancelBookingReminder(this@MyBookingsActivity, b.bookingId)
                    Sound.error(this@MyBookingsActivity)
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

    // ---------------- Reschedule (bottom sheet) ----------------

    private fun openReschedule(b: BookingCard) {
        val sheet = BottomSheetDialog(this)
        val v = layoutInflater.inflate(R.layout.sheet_reschedule, null)
        sheet.setContentView(v)

        v.findViewById<TextView>(R.id.tvSheetSub).text = "${b.serviceName} · ${b.petName}"
        val llDates = v.findViewById<LinearLayout>(R.id.llDates)
        val llTimes = v.findViewById<LinearLayout>(R.id.llTimes)
        val btnSave = v.findViewById<TextView>(R.id.btnSave)

        val days = DateUtil.nextDays(14)
        var pickDate = if (b.date in days) b.date else days.first()
        var pickTime: String? = if (pickDate == b.date) b.time else null

        fun refreshSave() {
            val changed = pickTime != null && !(pickDate == b.date && pickTime == b.time)
            btnSave.isEnabled = changed
            btnSave.alpha = if (changed) 1f else 0.45f
        }

        fun renderTimes() {
            lifecycleScope.launch {
                val taken = db.bookingDao().takenTimes(pickDate, b.bookingId)
                val closed = db.slotDao().closedTimesNow(pickDate)
                val now = SimpleDateFormat("HH:mm", Locale.US).format(Date())
                val isToday = pickDate == DateUtil.today()

                llTimes.removeAllViews()
                DateUtil.SLOT_TIMES.chunked(3).forEach { rowTimes ->
                    val row = LinearLayout(this@MyBookingsActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                    }
                    rowTimes.forEachIndexed { i, t ->
                        val free = t !in taken && t !in closed && !(isToday && t <= now)
                        val on = t == pickTime
                        row.addView(TextView(this@MyBookingsActivity).apply {
                            text = DateUtil.timeLabel(t)
                            gravity = Gravity.CENTER
                            textSize = 13f
                            setTypeface(typeface, android.graphics.Typeface.BOLD)
                            setTextColor(
                                Color.parseColor(
                                    when {
                                        on -> "#FFFFFF"
                                        free -> "#2E2560"
                                        else -> "#B8B3C7"
                                    }
                                )
                            )
                            background = when {
                                on -> shape(Color.parseColor("#6750A4"), radiusDp = 14)
                                free -> shape(Color.WHITE, Color.parseColor("#DCD2F2"), 1, 14)
                                else -> shape(Color.parseColor("#F1EFF6"), radiusDp = 14)
                            }
                            isEnabled = free
                            layoutParams = LinearLayout.LayoutParams(0, pxOf(46), 1f).also {
                                if (i > 0) it.marginStart = pxOf(8)
                                it.bottomMargin = pxOf(8)
                            }
                            setOnClickListener {
                                Sound.tap(this@MyBookingsActivity)
                                pickTime = t
                                renderTimes()
                                refreshSave()
                            }
                        })
                    }
                    // isi ruang kosong kalau baris terakhir kurang dari 3
                    repeat(3 - rowTimes.size) {
                        row.addView(View(this@MyBookingsActivity).apply {
                            layoutParams = LinearLayout.LayoutParams(0, pxOf(46), 1f).also { it.marginStart = pxOf(8) }
                        })
                    }
                    llTimes.addView(row)
                }
                llTimes.applyNunito()
            }
        }

        fun renderDates() {
            llDates.removeAllViews()
            days.forEach { d ->
                val on = d == pickDate
                val chip = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    background = if (on) shape(Color.parseColor("#6750A4"), radiusDp = 16)
                    else shape(Color.WHITE, Color.parseColor("#DCD2F2"), 1, 16)
                    layoutParams = LinearLayout.LayoutParams(pxOf(56), pxOf(70)).also { it.marginEnd = pxOf(8) }
                    setOnClickListener {
                        Sound.tap(this@MyBookingsActivity)
                        pickDate = d
                        pickTime = if (d == b.date) b.time else null
                        renderDates()
                        renderTimes()
                        refreshSave()
                    }
                }
                chip.addView(TextView(this).apply {
                    text = DateUtil.dayShort(d)
                    textSize = 12f
                    gravity = Gravity.CENTER
                    setTextColor(Color.parseColor(if (on) "#FFFFFF" else "#5E5873"))
                })
                chip.addView(TextView(this).apply {
                    text = DateUtil.dayNumber(d)
                    textSize = 19f
                    gravity = Gravity.CENTER
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                    setTextColor(Color.parseColor(if (on) "#FFFFFF" else "#2E2560"))
                })
                llDates.addView(chip)
            }
            llDates.applyNunito()
        }

        renderDates()
        renderTimes()
        refreshSave()

        btnSave.setOnClickListener {
            val time = pickTime ?: return@setOnClickListener
            lifecycleScope.launch {
                db.bookingDao().reschedule(b.bookingId, pickDate, time)
                // Peringatan lama diganti dengan masa baru
                Reminders.scheduleBookingReminder(this@MyBookingsActivity, b.bookingId, pickDate, time)
                Sound.success(this@MyBookingsActivity)
                NotifyHelper.show(
                    this@MyBookingsActivity,
                    "Booking rescheduled",
                    "${b.petName}'s ${b.serviceName} moved to ${prettyDate(pickDate)}, ${DateUtil.timeLabel(time)}. Waiting for clinic approval."
                )
                sheet.dismiss()
            }
        }

        v.applyNunito()
        sheet.show()
    }

    private fun prettyDate(date: String): String {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date) ?: return date
        return SimpleDateFormat("EEE, d MMM", Locale.ENGLISH).format(parsed)
    }
}
