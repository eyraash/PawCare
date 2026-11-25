package com.example.pawcare.ui.booking

import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.LiveData
import com.example.pawcare.R
import com.example.pawcare.data.AppDatabase
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ChooseSlotActivity : AppCompatActivity() {

    private lateinit var llDates: LinearLayout
    private lateinit var glSlots: GridLayout
    private lateinit var tvSlot: TextView

    private val dateChips = mutableListOf<Pair<TextView, String>>()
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
        val btnBack = findViewById<TextView>(R.id.btnBack)
        val btnNext = findViewById<TextView>(R.id.btnNext)

        // Data dari skrin Choose Service
        val petId = intent.getIntExtra(ChooseServiceActivity.EXTRA_PET_ID, -1)
        val petName = intent.getStringExtra(ChooseServiceActivity.EXTRA_PET_NAME) ?: ""
        val serviceId = intent.getIntExtra(ChooseServiceActivity.EXTRA_SERVICE_ID, -1)
        val serviceName = intent.getStringExtra(ChooseServiceActivity.EXTRA_SERVICE_NAME) ?: ""
        val price = intent.getDoubleExtra(ChooseServiceActivity.EXTRA_PRICE, 0.0)

        findViewById<TextView>(R.id.tvSummaryTitle).text = "$petName · $serviceName"
        findViewById<TextView>(R.id.tvSummaryPrice).text = "RM${price.toInt()}"
        findViewById<View>(R.id.cardSummary).background = shape(Color.WHITE, BORDER, 1, 16)

        btnBack.background = shape(Color.WHITE, BORDER, 1, 20)
        btnBack.setOnClickListener { finish() }
        btnNext.background = shape(PURPLE, radiusDp = 14)

        buildDateChips()
        selectDate(dateChips.first().second)

        btnNext.setOnClickListener {
            val date = selectedDate
            val time = selectedTime
            if (date == null || time == null) {
                Toast.makeText(this, "Please pick a time", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val next = Intent(this, ReviewActivity::class.java)
            next.putExtra(ChooseServiceActivity.EXTRA_PET_ID, petId)
            next.putExtra(ChooseServiceActivity.EXTRA_PET_NAME, petName)
            next.putExtra(ChooseServiceActivity.EXTRA_SERVICE_ID, serviceId)
            next.putExtra(ChooseServiceActivity.EXTRA_SERVICE_NAME, serviceName)
            next.putExtra(ChooseServiceActivity.EXTRA_PRICE, price)
            next.putExtra(EXTRA_DATE, date)
            next.putExtra(EXTRA_TIME, time)
            startActivity(next)
        }
    }

    /** 14 hari bermula hari ini: hari kecil di atas, tarikh besar di bawah. */
    private fun buildDateChips() {
        val fmtKey = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val fmtDow = SimpleDateFormat("EEE", Locale.ENGLISH)
        val fmtNum = SimpleDateFormat("d", Locale.ENGLISH)
        val cal = Calendar.getInstance()
        repeat(14) {
            val d = cal.time
            val key = fmtKey.format(d)
            val dow = fmtDow.format(d)
            val num = fmtNum.format(d)

            val sp = SpannableString("$dow\n$num")
            sp.setSpan(RelativeSizeSpan(1.5f), dow.length + 1, sp.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sp.setSpan(StyleSpan(Typeface.BOLD), dow.length + 1, sp.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

            val chip = TextView(this).apply {
                text = sp
                gravity = Gravity.CENTER
                textSize = 12f
                layoutParams = LinearLayout.LayoutParams(pxOf(58), pxOf(72)).also { it.marginEnd = pxOf(8) }
                setOnClickListener { selectDate(key) }
            }
            llDates.addView(chip)
            dateChips.add(chip to key)
            dateObjs[key] = d
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
    }

    private fun selectDate(date: String) {
        selectedDate = date
        selectedTime = null

        dateChips.forEach { (chip, key) ->
            val on = key == date
            chip.background = if (on) shape(PURPLE, radiusDp = 14) else shape(Color.WHITE, BORDER, 1, 14)
            chip.setTextColor(if (on) Color.WHITE else TEXT_DARK)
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

        for (time in TIMES) {
            val unavailable = time in closedTimes ||
                    time in bookedTimes ||
                    (date == today && time <= nowTime)   // masa yang dah lepas hari ini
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
                        background = shape(DISABLED_BG, radiusDp = 12)
                        setTextColor(TEXT_GREY)
                        paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                    }
                    on -> {
                        background = shape(PURPLE, radiusDp = 12)
                        setTextColor(Color.WHITE)
                    }
                    else -> {
                        background = shape(Color.WHITE, PURPLE, 1, 12)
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
                it.height = pxOf(48)
                it.setMargins(pxOf(4), pxOf(4), pxOf(4), pxOf(4))
            }
            glSlots.addView(cell, lp)
        }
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
            "Pick a time"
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

        // Slot masa yang ditawarkan. Ubah senarai ini kalau nak waktu lain.
        private val TIMES = listOf(
            "09:00", "10:00", "11:00", "12:00", "14:00",
            "15:00", "16:00", "17:00", "18:00"
        )
    }
}