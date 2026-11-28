package com.example.pawcare.ui.booking

import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.LiveData
import androidx.lifecycle.lifecycleScope
import com.example.pawcare.R
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.util.Session
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ChooseSlotActivity : AppCompatActivity() {

    private class DateChip(
        val box: LinearLayout,
        val dow: TextView,
        val num: TextView,
        val key: String
    )

    private lateinit var llDates: LinearLayout
    private lateinit var glSlots: GridLayout
    private lateinit var tvSlot: TextView
    private lateinit var tvMonth: TextView

    private val dateChips = mutableListOf<DateChip>()
    private val dateObjs = mutableMapOf<String, Date>()
    private var selectedDate: String? = null
    private var selectedTime: String? = null

    private var closedTimes: List<String> = emptyList()
    private var bookedTimes: List<String> = emptyList()
    private var closedLive: LiveData<List<String>>? = null
    private var bookedLive: LiveData<List<String>>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_choose_slot)

        llDates = findViewById(R.id.llDates)
        glSlots = findViewById(R.id.glSlots)
        tvSlot = findViewById(R.id.tvSlot)
        tvMonth = findViewById(R.id.tvMonth)
        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val btnNext = findViewById<TextView>(R.id.btnNext)
        val btnChange = findViewById<TextView>(R.id.btnChange)
        val tvAvatar = findViewById<TextView>(R.id.tvAvatar)
        val ivAvatar = findViewById<ImageView>(R.id.ivAvatar)
        val tvSummaryTitle = findViewById<TextView>(R.id.tvSummaryTitle)
        val tvSummarySub = findViewById<TextView>(R.id.tvSummarySub)

        // Data dari skrin Choose Service
        val petId = intent.getIntExtra(ChooseServiceActivity.EXTRA_PET_ID, -1)
        val petName = intent.getStringExtra(ChooseServiceActivity.EXTRA_PET_NAME) ?: ""
        val serviceId = intent.getIntExtra(ChooseServiceActivity.EXTRA_SERVICE_ID, -1)
        val serviceName = intent.getStringExtra(ChooseServiceActivity.EXTRA_SERVICE_NAME) ?: ""
        val price = intent.getDoubleExtra(ChooseServiceActivity.EXTRA_PRICE, 0.0)
        val serviceIds = intent.getIntArrayExtra(ChooseServiceActivity.EXTRA_SERVICE_IDS) ?: intArrayOf(serviceId)
        val totalMin = intent.getIntExtra(ChooseServiceActivity.EXTRA_DURATION, 0)

        // TEMP untuk test: kalau belum login, guna akaun Aina (id 2). Buang bila dah sambung dengan Login.
        val userId = Session(this).userId.let { if (it == -1) 2 else it }
        val db = AppDatabase.get(this)

        // ----- Gaya (nilai sebenar dari design) -----
        btnBack.background = shape(Color.WHITE, BORDER, 1.5f, 16)
        btnBack.setOnClickListener { finish() }
        btnChange.setOnClickListener { finish() }

        btnNext.background = shape(PURPLE, radiusDp = 18)
        btnNext.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_arrow_next, 0)
        btnNext.compoundDrawablePadding = pxOf(6)

        findViewById<View>(R.id.cardSummary).background = shape(PURPLE_LIGHT, radiusDp = 20)
        findViewById<View>(R.id.avatarBox).background = shape(Color.WHITE, radiusDp = 18)

        // Bar progress: 3 ungu, 1 lavender
        val llProgress = findViewById<LinearLayout>(R.id.llProgress)
        for (i in 0 until llProgress.childCount) {
            llProgress.getChildAt(i).background =
                shape(if (i < 3) PURPLE else PROGRESS_OFF, radiusDp = 3)
        }

        // Bar bawah: putih, bucu atas bulat 26
        val r = pxOf(26).toFloat()
        findViewById<View>(R.id.bottomBar).background = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
        }

        // Legend
        findViewById<View>(R.id.legendFree).background = shape(Color.WHITE, RING, 1.5f, 3)
        findViewById<View>(R.id.legendPicked).background = shape(PURPLE, radiusDp = 3)
        findViewById<View>(R.id.legendFull).background = shape(DISABLED_BG, radiusDp = 3)

        // ----- Kad ringkasan -----
        tvSummaryTitle.text = "$petName · $serviceName"
        tvSummarySub.text = "RM${price.toInt()}"

        // Tempoh servis ("90 min · RM50")
        if (totalMin > 0) {
            tvSummarySub.text = "$totalMin min · RM${price.toInt()}"
        } else lifecycleScope.launch {
            val s = db.serviceDao().getById(serviceId)
            if (s != null) tvSummarySub.text = "${s.durationMin} min · RM${price.toInt()}"
        }
        tvSummaryTitle.maxLines = 2

        // Gambar pet ikut jenis (kucing / anjing)
        db.petDao().getByOwner(userId).observe(this) { pets ->
            val pet = pets.firstOrNull { it.petId == petId } ?: return@observe
            val res = petImageRes(pet.type)
            if (res != 0) {
                ivAvatar.setImageResource(res)
                ivAvatar.visibility = View.VISIBLE
                tvAvatar.visibility = View.GONE
            } else {
                tvAvatar.text = if (pet.type == "Cat") "🐱" else "🐶"
            }
        }

        buildDateChips()
        selectDate(dateChips.first().key)

        btnNext.setOnClickListener {
            val date = selectedDate
            val time = selectedTime
            if (date == null || time == null) {
                Toast.makeText(this, "No free time on this day", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val next = Intent(this, ReviewActivity::class.java)
            next.putExtra(ChooseServiceActivity.EXTRA_PET_ID, petId)
            next.putExtra(ChooseServiceActivity.EXTRA_PET_NAME, petName)
            next.putExtra(ChooseServiceActivity.EXTRA_SERVICE_ID, serviceId)
            next.putExtra(ChooseServiceActivity.EXTRA_SERVICE_NAME, serviceName)
            next.putExtra(ChooseServiceActivity.EXTRA_PRICE, price)
            next.putExtra(ChooseServiceActivity.EXTRA_SERVICE_IDS, serviceIds)
            next.putExtra(EXTRA_DATE, date)
            next.putExtra(EXTRA_TIME, time)
            startActivity(next)
        }

        findViewById<View>(R.id.main).applyNunito()
    }

    /** 14 hari bermula hari ini. Lima chip pertama muat tepat selebar skrin (jarak 8). */
    private fun buildDateChips() {
        val fmtKey = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val fmtDow = SimpleDateFormat("EEE", Locale.ENGLISH)
        val fmtNum = SimpleDateFormat("d", Locale.ENGLISH)
        val cal = Calendar.getInstance()
        var first: Date? = null
        var last: Date? = null

        val chipW = (resources.displayMetrics.widthPixels - pxOf(40) - pxOf(8) * 4) / 5

        repeat(14) {
            val d = cal.time
            if (first == null) first = d
            last = d
            val key = fmtKey.format(d)

            val tvDow = TextView(this).apply {
                text = fmtDow.format(d)
                textSize = 12f
                gravity = Gravity.CENTER
            }
            val tvNum = TextView(this).apply {
                text = fmtNum.format(d)
                textSize = 22f
                setTypeface(null, Typeface.BOLD)
                setPadding(0, pxOf(2), 0, 0)
                gravity = Gravity.CENTER
            }
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(chipW, pxOf(74)).also { it.marginEnd = pxOf(8) }
                addView(tvDow)
                addView(tvNum)
                setOnClickListener { selectDate(key) }
            }
            llDates.addView(box)
            dateChips.add(DateChip(box, tvDow, tvNum, key))
            dateObjs[key] = d
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        llDates.applyNunito()

        // Label bulan: "Nov – Dec 2026" atau "Nov 2026"
        val fMonth = SimpleDateFormat("MMM", Locale.ENGLISH)
        val fYear = SimpleDateFormat("yyyy", Locale.ENGLISH)
        val m1 = fMonth.format(first!!)
        val m2 = fMonth.format(last!!)
        val yr = fYear.format(last!!)
        tvMonth.text = if (m1 == m2) "$m1 $yr" else "$m1 – $m2 $yr"
    }

    private fun selectDate(date: String) {
        selectedDate = date
        selectedTime = null

        dateChips.forEach { c ->
            val on = c.key == date
            c.box.background = if (on) shape(PURPLE, PURPLE, 1.5f, 20)
            else shape(Color.WHITE, BORDER, 1.5f, 20)
            val fg = if (on) Color.WHITE else TEXT_DARK
            c.dow.setTextColor(fg)
            c.num.setTextColor(fg)
            // Bayang ungu untuk tarikh yang dipilih
            c.box.elevation = if (on) pxOf(8).toFloat() else 0f
            if (Build.VERSION.SDK_INT >= 28) c.box.outlineSpotShadowColor = PURPLE
        }

        // Berhenti dengar tarikh lama, mula dengar tarikh baru
        closedLive?.removeObservers(this)
        bookedLive?.removeObservers(this)

        val db = AppDatabase.get(this)
        closedLive = db.slotDao().closedTimes(date).also {
            it.observe(this) { list ->
                closedTimes = list
                renderSlots()
            }
        }
        bookedLive = db.bookingDao().bookedTimes(date).also {
            it.observe(this) { list ->
                bookedTimes = list
                renderSlots()
            }
        }
        renderSlots()
    }

    private fun renderSlots() {
        val date = selectedDate ?: return
        glSlots.removeAllViews()

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val nowTime = SimpleDateFormat("HH:mm", Locale.US).format(Date())

        fun isUnavailable(time: String) =
            time in closedTimes ||
                    time in bookedTimes ||
                    (date == today && time <= nowTime)   // masa yang dah lepas hari ini

        // Pilih slot kosong pertama secara automatik (macam dalam design)
        val available = TIMES.filter { !isUnavailable(it) }
        val st = selectedTime
        if (st == null || st !in available) selectedTime = available.firstOrNull()

        for (time in TIMES) {
            val unavailable = isUnavailable(time)
            val on = time == selectedTime

            val cell = TextView(this).apply {
                text = displayTime(time)
                gravity = Gravity.CENTER
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                isEnabled = !unavailable
                isClickable = !unavailable
                when {
                    unavailable -> {
                        background = shape(DISABLED_BG, DISABLED_BG, 1.5f, 16)
                        setTextColor(DISABLED_TEXT)
                        paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                    }
                    on -> {
                        background = shape(PURPLE, PURPLE, 1.5f, 16)
                        setTextColor(Color.WHITE)
                    }
                    else -> {
                        background = shape(Color.WHITE, RING, 1.5f, 16)
                        setTextColor(TEXT_DARK)
                    }
                }
                setOnClickListener {
                    selectedTime = time
                    renderSlots()
                }
            }
            val lp = GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, 1f)
            ).also {
                it.width = 0
                it.height = pxOf(50)
                it.setMargins(pxOf(5), pxOf(5), pxOf(5), pxOf(5))
            }
            glSlots.addView(cell, lp)
        }
        glSlots.applyNunito()
        updateBottom()
    }

    private fun updateBottom() {
        val date = selectedDate
        val time = selectedTime
        tvSlot.text = if (date != null && time != null) {
            val d = dateObjs[date]
            val dateText = if (d != null) SimpleDateFormat("EEE, d MMM", Locale.ENGLISH).format(d) else date
            "$dateText · ${displayTime(time)}"
        } else {
            "No free time"
        }
    }

    /** "14:00" -> "2:00 PM" (hanya untuk paparan; database tetap simpan "14:00"). */
    private fun displayTime(time: String): String {
        val parsed = SimpleDateFormat("HH:mm", Locale.US).parse(time) ?: return time
        return SimpleDateFormat("h:mm a", Locale.ENGLISH).format(parsed)
    }

    companion object {
        const val EXTRA_DATE = "date"   // format yyyy-MM-dd
        const val EXTRA_TIME = "time"   // format HH:mm

        // Slot masa yang ditawarkan (sama dengan design)
        private val TIMES = listOf(
            "09:00", "10:00", "11:00", "12:00", "14:00",
            "15:00", "16:00", "17:00", "18:00"
        )
    }
}