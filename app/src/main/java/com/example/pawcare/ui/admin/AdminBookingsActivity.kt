package com.example.pawcare.ui.admin

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.lifecycle.lifecycleScope
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.util.DateUtil
import com.example.pawcare.work.Reminders
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pawcare.R
import com.example.pawcare.data.Booking
import com.example.pawcare.data.BookingDetail
import com.example.pawcare.data.BookingPayment
import com.example.pawcare.util.Sound
import com.example.pawcare.util.padForSystemBars
import com.example.pawcare.util.textColor
import com.example.pawcare.util.tint
import com.google.android.material.bottomnavigation.BottomNavigationView

/** A2 · Manage Bookings */
class AdminBookingsActivity : AppCompatActivity() {

    private val vm: AdminViewModel by viewModels()
    private var all: List<BookingDetail> = emptyList()
    private var filter = "All"
    private var query = ""

    private lateinit var adapter: BookingAdapter
    private lateinit var empty: TextView
    private lateinit var chips: Map<String, TextView>

    override fun onCreate(savedInstanceState: Bundle?) {
        // Bahagian admin sentiasa tema cerah (tak ikut dark mode user)
        delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_admin_bookings)
        findViewById<View>(R.id.root).padForSystemBars()

        empty = findViewById(R.id.tvEmpty)
        adapter = BookingAdapter(
            onAction = { b, status ->
                vm.setBookingStatus(b.bookingId, status)
                // Bayar di kaunter: bila Mark done, tanda sebagai sudah bayar
                if (status == Booking.DONE && !b.paid) {
                    lifecycleScope.launch {
                        AppDatabase.get(this@AdminBookingsActivity).bookingDao()
                            .savePayment(BookingPayment(b.bookingId, b.payMethod, true))
                    }
                }
                if (status == Booking.REJECTED) Sound.error(this) else Sound.success(this)
                Toast.makeText(this, "${b.petName}: $status", Toast.LENGTH_SHORT).show()
            },
            onReschedule = { b ->
                Sound.tap(this)
                openReschedule(b)
            }
        )
        findViewById<RecyclerView>(R.id.rvBookings).apply {
            layoutManager = LinearLayoutManager(this@AdminBookingsActivity)
            adapter = this@AdminBookingsActivity.adapter
        }

        chips = mapOf(
            "All" to findViewById(R.id.chipAll),
            Booking.PENDING to findViewById(R.id.chipPending),
            Booking.CONFIRMED to findViewById(R.id.chipConfirmed),
            Booking.DONE to findViewById(R.id.chipDone)
        )
        chips.forEach { (key, chip) ->
            chip.setOnClickListener {
                Sound.tap(this)
                filter = key
                render()
            }
        }

        findViewById<EditText>(R.id.etSearch).doAfterTextChanged {
            query = it?.toString()?.trim().orEmpty()
            render()
        }

        vm.allBookings.observe(this) {
            all = it
            render()
        }

        AdminNav.setup(this, findViewById<BottomNavigationView>(R.id.bottomNav), R.id.nav_bookings)
    }

    private fun render() {
        chips.forEach { (key, chip) ->
            val on = key == filter
            chip.tint(if (on) R.color.ink else R.color.white)
            chip.textColor(if (on) R.color.white else R.color.body)
        }
        val list = all.filter { b ->
            (filter == "All" || b.status == filter) &&
                    (query.isEmpty() ||
                            b.petName.contains(query, ignoreCase = true) ||
                            b.ownerName.contains(query, ignoreCase = true) ||
                            b.serviceName.contains(query, ignoreCase = true))
        }
        adapter.submitList(list)
        empty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    // ---------------- Reschedule (admin) ----------------

    /** Panel dari bawah: pilih tarikh + masa baru. Slot penuh/ditutup tak boleh dipilih. */
    private fun openReschedule(b: BookingDetail) {
        val db = AppDatabase.get(this)
        val sheet = BottomSheetDialog(this)
        val v = layoutInflater.inflate(R.layout.sheet_reschedule, null)
        sheet.setContentView(v)

        v.findViewById<TextView>(R.id.tvSheetSub).text = "${b.petName} · ${b.serviceName} · ${b.ownerName}"
        // Teks nota di bawah butang (anak terakhir) – mesej untuk admin
        val root = v as ViewGroup
        (root.getChildAt(root.childCount - 1) as? TextView)?.text =
            "Status stays the same. The owner sees the new time in My Bookings."
        val llDates = v.findViewById<LinearLayout>(R.id.llDates)
        val llTimes = v.findViewById<LinearLayout>(R.id.llTimes)
        val btnSave = v.findViewById<TextView>(R.id.btnSave)

        val days = DateUtil.nextDays(14)
        var pickDate = if (b.date in days) b.date else days.first()
        var pickTime: String? = if (pickDate == b.date) b.time else null

        fun px(dp: Int) = (dp * resources.displayMetrics.density).toInt()
        fun box(fill: String, stroke: String? = null, radius: Int = 14) = GradientDrawable().apply {
            setColor(Color.parseColor(fill))
            cornerRadius = px(radius).toFloat()
            if (stroke != null) setStroke(px(1), Color.parseColor(stroke))
        }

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
                    val row = LinearLayout(this@AdminBookingsActivity).apply { orientation = LinearLayout.HORIZONTAL }
                    rowTimes.forEachIndexed { i, t ->
                        val free = t !in taken && t !in closed && !(isToday && t <= now)
                        val on = t == pickTime
                        row.addView(TextView(this@AdminBookingsActivity).apply {
                            text = DateUtil.timeLabel(t)
                            gravity = Gravity.CENTER
                            textSize = 13f
                            setTypeface(typeface, Typeface.BOLD)
                            setTextColor(Color.parseColor(if (on) "#FFFFFF" else if (free) "#2E2560" else "#B8B3C7"))
                            background = when {
                                on -> box("#6750A4")
                                free -> box("#FFFFFF", "#DCD2F2")
                                else -> box("#F1EFF6")
                            }
                            isEnabled = free
                            layoutParams = LinearLayout.LayoutParams(0, px(46), 1f).also {
                                if (i > 0) it.marginStart = px(8)
                                it.bottomMargin = px(8)
                            }
                            setOnClickListener {
                                Sound.tap(this@AdminBookingsActivity)
                                pickTime = t
                                renderTimes()
                                refreshSave()
                            }
                        })
                    }
                    repeat(3 - rowTimes.size) {
                        row.addView(View(this@AdminBookingsActivity).apply {
                            layoutParams = LinearLayout.LayoutParams(0, px(46), 1f).also { it.marginStart = px(8) }
                        })
                    }
                    llTimes.addView(row)
                }
            }
        }

        fun renderDates() {
            llDates.removeAllViews()
            days.forEach { d ->
                val on = d == pickDate
                val chip = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    background = if (on) box("#6750A4", radius = 16) else box("#FFFFFF", "#DCD2F2", 16)
                    layoutParams = LinearLayout.LayoutParams(px(56), px(70)).also { it.marginEnd = px(8) }
                    setOnClickListener {
                        Sound.tap(this@AdminBookingsActivity)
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
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(Color.parseColor(if (on) "#FFFFFF" else "#2E2560"))
                })
                llDates.addView(chip)
            }
        }

        renderDates()
        renderTimes()
        refreshSave()

        btnSave.setOnClickListener {
            val time = pickTime ?: return@setOnClickListener
            lifecycleScope.launch {
                db.bookingDao().moveBooking(b.bookingId, pickDate, time)
                // Peringatan user ikut masa baru (Background Task)
                Reminders.scheduleBookingReminder(this@AdminBookingsActivity, b.bookingId, pickDate, time)
                Sound.success(this@AdminBookingsActivity)
                Toast.makeText(
                    this@AdminBookingsActivity,
                    "${b.petName} moved to ${DateUtil.pretty(pickDate)}, ${DateUtil.timeLabel(time)}",
                    Toast.LENGTH_SHORT
                ).show()
                sheet.dismiss()
            }
        }
        sheet.show()
    }
}
