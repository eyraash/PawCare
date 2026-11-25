package com.example.pawcare.ui.booking

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.pawcare.MainActivity
import com.example.pawcare.R
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.Booking
import com.example.pawcare.util.Session
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class ReviewActivity : AppCompatActivity() {

    private var selectedPayment = 0
    private lateinit var llPayments: LinearLayout

    private val payments = listOf(
        "🏪" to "Pay at the counter",
        "🏦" to "Online banking (FPX)",
        "💳" to "Debit / credit card"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_review)

        // Data dari skrin sebelum ini
        val petId = intent.getIntExtra(ChooseServiceActivity.EXTRA_PET_ID, -1)
        val petName = intent.getStringExtra(ChooseServiceActivity.EXTRA_PET_NAME) ?: ""
        val serviceId = intent.getIntExtra(ChooseServiceActivity.EXTRA_SERVICE_ID, -1)
        val serviceName = intent.getStringExtra(ChooseServiceActivity.EXTRA_SERVICE_NAME) ?: ""
        val price = intent.getDoubleExtra(ChooseServiceActivity.EXTRA_PRICE, 0.0)
        val date = intent.getStringExtra(ChooseSlotActivity.EXTRA_DATE) ?: ""
        val time = intent.getStringExtra(ChooseSlotActivity.EXTRA_TIME) ?: ""

        // TEMP untuk test: kalau belum login, guna akaun Aina (id 2). Buang bila dah sambung dengan Login.
        val userId = Session(this).userId.let { if (it == -1) 2 else it }

        val dateText = prettyDate(date)
        val timeText = prettyTime(time)

        val btnBack = findViewById<TextView>(R.id.btnBack)
        val btnEdit = findViewById<TextView>(R.id.btnEdit)
        val btnConfirm = findViewById<TextView>(R.id.btnConfirm)
        val etNote = findViewById<EditText>(R.id.etNote)
        llPayments = findViewById(R.id.llPayments)

        // Gaya
        btnBack.background = shape(Color.WHITE, BORDER, 1, 20)
        findViewById<View>(R.id.cardSummary).background = shape(PURPLE, radiusDp = 16)
        findViewById<View>(R.id.boxDate).background = shape(Color.WHITE, radiusDp = 12)
        findViewById<View>(R.id.boxTime).background = shape(Color.WHITE, radiusDp = 12)
        etNote.background = shape(Color.WHITE, BORDER, 1, 14)
        btnConfirm.background = shape(PURPLE, radiusDp = 14)

        // Isi maklumat
        findViewById<TextView>(R.id.tvPetService).text = "$serviceName · $petName"
        findViewById<TextView>(R.id.tvDate).text = dateText
        findViewById<TextView>(R.id.tvTime).text = timeText
        findViewById<TextView>(R.id.tvTotal).text = "RM${price.toInt()}"

        renderPayments()

        btnBack.setOnClickListener { finish() }
        btnEdit.setOnClickListener { finish() }

        btnConfirm.setOnClickListener {
            btnConfirm.isEnabled = false   // elak tekan dua kali
            lifecycleScope.launch {
                try {
                    AppDatabase.get(this@ReviewActivity).bookingDao().insert(
                        Booking(
                            userId = userId,
                            petId = petId,
                            serviceId = serviceId,
                            date = date,
                            time = time,
                            price = price,
                            note = etNote.text.toString().trim()
                        )
                    )

                    NotifyHelper.show(
                        this@ReviewActivity,
                        "Booking received",
                        "$petName's $serviceName on $dateText, $timeText is waiting for approval."
                    )
                    showConfirmed(petName, serviceName, price, dateText, timeText)
                } catch (e: Exception) {
                    btnConfirm.isEnabled = true
                    Toast.makeText(this@ReviewActivity, "Could not save booking", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /** Tiga pilihan bayaran. Yang dipilih ada border ungu. */
    private fun renderPayments() {
        llPayments.removeAllViews()
        payments.forEachIndexed { index, (icon, label) ->
            val on = index == selectedPayment
            val row = TextView(this).apply {
                text = "$icon   $label" + if (on) "   ●" else ""
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (on) PURPLE else TEXT_DARK)
                setPadding(pxOf(16), pxOf(16), pxOf(16), pxOf(16))
                background = if (on) shape(PURPLE_LIGHT, PURPLE, 2, 14)
                else shape(Color.WHITE, BORDER, 1, 14)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).also { it.bottomMargin = pxOf(8) }
                setOnClickListener {
                    selectedPayment = index
                    renderPayments()
                }
            }
            llPayments.addView(row)
        }
    }

    /** Tukar ke skrin "Booking Confirmed!". */
    private fun showConfirmed(petName: String, serviceName: String, price: Double, dateText: String, timeText: String) {
        findViewById<View>(R.id.containerReview).visibility = View.GONE
        findViewById<View>(R.id.containerConfirmed).visibility = View.VISIBLE

        findViewById<TextView>(R.id.tvCheck).background = shape(PURPLE, radiusDp = 48, oval = true)
        findViewById<View>(R.id.cardConfirmed).background = shape(Color.WHITE, BORDER, 1, 16)

        findViewById<TextView>(R.id.tvConfirmMsg).text = "$petName's $serviceName is all set.\nSee you soon!"
        findViewById<TextView>(R.id.tvConfService).text = "$serviceName · $petName"
        findViewById<TextView>(R.id.tvConfPrice).text = "RM${price.toInt()}"
        findViewById<TextView>(R.id.tvConfWhen).text = "$dateText · $timeText"

        val btnView = findViewById<TextView>(R.id.btnViewBookings)
        val btnHome = findViewById<TextView>(R.id.btnBackHome)
        btnView.background = shape(PURPLE, radiusDp = 14)
        btnHome.background = shape(Color.WHITE, PURPLE, 2, 14)

        btnView.setOnClickListener {
            startActivity(Intent(this, MyBookingsActivity::class.java))
            finish()
        }
        btnHome.setOnClickListener {
            val home = Intent(this, MainActivity::class.java)
            home.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(home)
            finish()
        }
    }

    /** "2026-11-28" -> "Sat, 28 Nov" (untuk paparan sahaja). */
    private fun prettyDate(date: String): String {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date) ?: return date
        return SimpleDateFormat("EEE, d MMM", Locale.ENGLISH).format(parsed)
    }

    /** "14:00" -> "2:00 PM" (untuk paparan sahaja). */
    private fun prettyTime(time: String): String {
        val parsed = SimpleDateFormat("HH:mm", Locale.US).parse(time) ?: return time
        return SimpleDateFormat("h:mm a", Locale.ENGLISH).format(parsed)
    }
}