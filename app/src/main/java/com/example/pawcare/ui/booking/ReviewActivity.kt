package com.example.pawcare.ui.booking

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.room.withTransaction
import com.example.pawcare.MainActivity
import com.example.pawcare.R
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.Booking
import com.example.pawcare.data.BookingService
import com.example.pawcare.data.BookingPayment
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.example.pawcare.util.Session
import com.example.pawcare.util.Sound
import com.example.pawcare.work.Reminders
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class ReviewActivity : AppCompatActivity() {

    private var selectedPayment = 0
    private lateinit var llPayments: LinearLayout

    private val payments = listOf(
        R.drawable.ic_pay_counter to "Pay at the counter",
        R.drawable.ic_pay_bank to "Online banking (FPX)",
        R.drawable.ic_pay_card to "Debit / credit card"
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
        val serviceIds = intent.getIntArrayExtra(ChooseServiceActivity.EXTRA_SERVICE_IDS) ?: intArrayOf(serviceId)
        val date = intent.getStringExtra(ChooseSlotActivity.EXTRA_DATE) ?: ""
        val time = intent.getStringExtra(ChooseSlotActivity.EXTRA_TIME) ?: ""

        // TEMP untuk test: kalau belum login, guna akaun Aina (id 2). Buang bila dah sambung dengan Login.
        val userId = Session(this).userId.let { if (it == -1) 2 else it }

        val dateText = prettyDate(date)
        val timeText = prettyTime(time)

        val btnBack = findViewById<View>(R.id.btnBack)
        val btnEdit = findViewById<TextView>(R.id.btnEdit)
        val btnConfirm = findViewById<TextView>(R.id.btnConfirm)
        val etNote = findViewById<EditText>(R.id.etNote)
        llPayments = findViewById(R.id.llPayments)

        // Isi maklumat (gaya dah ada dalam layout, ikut mockup V3)
        findViewById<TextView>(R.id.tvPetService).text = serviceName
        findViewById<TextView>(R.id.tvRvPet).text = petName
        findViewById<TextView>(R.id.tvNoteLabel).text = android.text.SpannableStringBuilder("Note for the groomer ").apply {
            val start = length
            append("(optional)")
            setSpan(android.text.style.ForegroundColorSpan(TEXT_GREY), start, length, 0)
        }
        etNote.hint = "e.g. $petName gets nervous around dryers"

        // Gambar kucing/anjing + baka
        lifecycleScope.launch {
            val pet = AppDatabase.get(this@ReviewActivity).petDao().getOwnedPet(petId, userId) ?: return@launch
            findViewById<ImageView>(R.id.ivRvPet).setImageResource(
                if (pet.type.equals("cat", true)) R.drawable.ic_pet_cat else R.drawable.ic_pet_dog
            )
            if (pet.breed.isNotBlank()) findViewById<TextView>(R.id.tvRvPet).text = "$petName · ${pet.breed}"
        }
        findViewById<TextView>(R.id.tvDate).text = dateText
        findViewById<TextView>(R.id.tvTime).text = timeText
        findViewById<TextView>(R.id.tvTotal).text = "RM${price.toInt()}"

        renderPayments()
        findViewById<View>(R.id.containerReview).applyNunito()

        btnBack.setOnClickListener { finish() }
        btnEdit.setOnClickListener { finish() }

        /** Simpan booking + servis + cara bayar, kemudian tunjuk skrin Booking Confirmed. */
        fun saveBooking(method: String, paid: Boolean) {
            btnConfirm.isEnabled = false   // elak tekan dua kali
            lifecycleScope.launch {
                try {
                    val db = AppDatabase.get(this@ReviewActivity)
                    var newId = -1
                    db.withTransaction {
                        val bookingId = db.bookingDao().insert(
                            Booking(
                                userId = userId,
                                petId = petId,
                                serviceId = serviceId,
                                date = date,
                                time = time,
                                price = price,
                                note = etNote.text.toString().trim()
                            )
                        ).toInt()
                        db.bookingDao().insertServices(serviceIds.map { BookingService(bookingId, it) })
                        db.bookingDao().savePayment(BookingPayment(bookingId, method, paid))
                        newId = bookingId
                    }
                    // BACKGROUND TASK: jadualkan peringatan 1 jam sebelum booking (WorkManager)
                    Reminders.scheduleBookingReminder(this@ReviewActivity, newId, date, time)

                    NotifyHelper.show(
                        this@ReviewActivity,
                        "Booking received",
                        "$petName's $serviceName on $dateText, $timeText is waiting for approval."
                    )
                    showConfirmed(petId, userId, petName, serviceName, price, dateText, timeText)
                    findViewById<TextView>(R.id.tvConfPayment).text = paymentLine(method, paid, price)
                } catch (e: Exception) {
                    btnConfirm.isEnabled = true
                    Toast.makeText(this@ReviewActivity, "Could not save booking", Toast.LENGTH_SHORT).show()
                }
            }
        }

        btnConfirm.setOnClickListener {
            when (selectedPayment) {
                0 -> saveBooking(BookingPayment.COUNTER, paid = false)          // bayar di kaunter nanti
                1 -> openDemoPayment(BookingPayment.FPX, price) { saveBooking(BookingPayment.FPX, paid = true) }
                else -> openDemoPayment(BookingPayment.CARD, price) { saveBooking(BookingPayment.CARD, paid = true) }
            }
        }
    }

    /** Teks ringkas cara bayar untuk skrin Booking Confirmed. */
    private fun paymentLine(method: String, paid: Boolean, price: Double): String = when {
        method == BookingPayment.COUNTER -> "Pay RM${price.toInt()} at the counter on the day"
        paid && method == BookingPayment.FPX -> "Paid RM${price.toInt()} · Online banking (demo)"
        paid -> "Paid RM${price.toInt()} · Card (demo)"
        else -> "Payment pending"
    }

    // ---------------- Bayaran DEMO (FPX / Kad) ----------------

    /**
     * Panel bayaran TIRUAN. Tiada duit sebenar ditolak – hanya untuk tunjuk aliran bayaran.
     * Bila user tekan Pay: tunggu 1.5 saat ("processing"), kemudian [onPaid] dipanggil.
     */
    private fun openDemoPayment(method: String, amount: Double, onPaid: () -> Unit) {
        val sheet = BottomSheetDialog(this)
        val v = layoutInflater.inflate(R.layout.sheet_payment, null)
        sheet.setContentView(v)

        val isFpx = method == BookingPayment.FPX
        v.findViewById<TextView>(R.id.tvPayTitle).text = if (isFpx) "Online banking (FPX)" else "Debit / credit card"
        v.findViewById<TextView>(R.id.tvPayAmount).text = "Amount: RM${amount.toInt()}"
        v.findViewById<View>(R.id.boxFpx).visibility = if (isFpx) View.VISIBLE else View.GONE
        v.findViewById<View>(R.id.boxCard).visibility = if (isFpx) View.GONE else View.VISIBLE

        val btnPay = v.findViewById<TextView>(R.id.btnPay)
        val progress = v.findViewById<View>(R.id.pbPay)
        btnPay.text = "Pay RM${amount.toInt()}"

        // FPX: pilih bank
        val banks = listOf("Maybank2u", "CIMB Clicks", "Bank Islam", "RHB Now", "Public Bank")
        var bank: String? = null
        val llBanks = v.findViewById<LinearLayout>(R.id.llBanks)
        fun renderBanks() {
            llBanks.removeAllViews()
            banks.forEach { name ->
                val on = name == bank
                llBanks.addView(TextView(this).apply {
                    text = name
                    textSize = 15f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(Color.parseColor("#2E2560"))
                    setPadding(pxOf(16), pxOf(14), pxOf(16), pxOf(14))
                    background = if (on) shape(Color.parseColor("#F7F4FD"), PURPLE, 2, 16)
                    else shape(Color.WHITE, CARD_BORDER, 1.5f, 16)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                    ).also { it.bottomMargin = pxOf(8) }
                    setOnClickListener {
                        Sound.tap(this@ReviewActivity)
                        bank = name
                        renderBanks()
                    }
                })
            }
            llBanks.applyNunito()
        }
        renderBanks()

        btnPay.setOnClickListener {
            // Semakan ringkas
            if (isFpx && bank == null) {
                Toast.makeText(this, "Please choose a bank", Toast.LENGTH_SHORT).show(); return@setOnClickListener
            }
            if (!isFpx) {
                val number = v.findViewById<EditText>(R.id.etCardNumber).text.toString().filter { it.isDigit() }
                val expiry = v.findViewById<EditText>(R.id.etExpiry).text.toString()
                val cvv = v.findViewById<EditText>(R.id.etCvv).text.toString()
                when {
                    number.length !in 13..19 -> { v.findViewById<EditText>(R.id.etCardNumber).error = "Enter a card number"; return@setOnClickListener }
                    !expiry.matches(Regex("""\d{2}/\d{2}""")) -> { v.findViewById<EditText>(R.id.etExpiry).error = "Use MM/YY"; return@setOnClickListener }
                    cvv.length != 3 -> { v.findViewById<EditText>(R.id.etCvv).error = "3 digits"; return@setOnClickListener }
                }
            }
            // "Processing" 1.5 saat, kemudian berjaya
            btnPay.text = ""
            btnPay.isEnabled = false
            progress.visibility = View.VISIBLE
            sheet.setCancelable(false)
            lifecycleScope.launch {
                kotlinx.coroutines.delay(1500)
                Sound.success(this@ReviewActivity)
                sheet.dismiss()
                onPaid()
            }
        }

        v.applyNunito()
        sheet.show()
    }

    /** Tiga pilihan bayaran – ikut mockup: kotak ikon lavender + bulatan radio. */
    private fun renderPayments() {
        llPayments.removeAllViews()
        payments.forEachIndexed { index, (icon, label) ->
            val on = index == selectedPayment
            val row = layoutInflater.inflate(R.layout.item_payment, llPayments, false)
            row.background = if (on) shape(Color.parseColor("#F7F4FD"), PURPLE, 2, 18)
            else shape(Color.WHITE, CARD_BORDER, 1.5f, 18)
            row.findViewById<ImageView>(R.id.ivPay).setImageResource(icon)
            row.findViewById<TextView>(R.id.tvPay).text = label
            // Radio: dipilih = cincin ungu tebal, tidak = cincin lavender nipis
            row.findViewById<View>(R.id.vPayDot).background =
                if (on) shape(Color.WHITE, PURPLE, 6, oval = true)
                else shape(Color.WHITE, RING, 2, oval = true)
            row.setOnClickListener {
                Sound.tap(this)
                selectedPayment = index
                renderPayments()
            }
            row.applyNunito()
            llPayments.addView(row)
        }
    }

    /** Tukar ke skrin "Booking Confirmed!" – ikut mockup V3 (skrin 6). */
    private fun showConfirmed(
        petId: Int, userId: Int, petName: String, serviceName: String,
        price: Double, dateText: String, timeText: String
    ) {
        findViewById<View>(R.id.containerReview).visibility = View.GONE
        findViewById<View>(R.id.containerConfirmed).visibility = View.VISIBLE
        Sound.success(this)
        findViewById<View>(R.id.containerConfirmed).applyNunito()

        val first = serviceName.lowercase(Locale.ENGLISH)
        findViewById<TextView>(R.id.tvConfirmMsg).text = "$petName's $first is all set. See you soon!"
        findViewById<TextView>(R.id.tvConfService).text = serviceName
        findViewById<TextView>(R.id.tvConfPet).text = petName
        findViewById<TextView>(R.id.tvConfPrice).text = "RM${price.toInt()}"
        findViewById<TextView>(R.id.tvConfDate).text = dateText
        findViewById<TextView>(R.id.tvConfTime).text = timeText

        // Gambar kucing/anjing + baka, ambil dari database
        lifecycleScope.launch {
            val pet = AppDatabase.get(this@ReviewActivity).petDao().getOwnedPet(petId, userId) ?: return@launch
            val isCat = pet.type.equals("cat", ignoreCase = true)
            findViewById<ImageView>(R.id.ivConfPet)
                .setImageResource(if (isCat) R.drawable.ic_pet_cat else R.drawable.ic_pet_dog)
            if (pet.breed.isNotBlank()) {
                findViewById<TextView>(R.id.tvConfPet).text = "$petName · ${pet.breed}"
            }
        }

        // Animasi: bulatan "pop" + konfeti jatuh
        findViewById<View>(R.id.checkRing).apply {
            scaleX = 0.3f; scaleY = 0.3f; alpha = 0f
            animate().scaleX(1f).scaleY(1f).alpha(1f)
                .setDuration(600).setInterpolator(OvershootInterpolator(2f)).start()
        }
        startConfetti(findViewById(R.id.confettiLayer))

        findViewById<View>(R.id.btnViewBookings).setOnClickListener {
            startActivity(Intent(this, MyBookingsActivity::class.java))
            finish()
        }
        findViewById<View>(R.id.btnBackHome).setOnClickListener {
            val home = Intent(this, MainActivity::class.java)
            home.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(home)
            finish()
        }
    }

    /** 12 kepingan konfeti berwarna yang jatuh berulang kali. */
    private fun startConfetti(layer: FrameLayout) {
        val colors = listOf("#6750A4", "#F28CA0", "#F5B544", "#7FC8A9", "#8FB8F2", "#C9B8F0")
        layer.post {
            val h = layer.height.toFloat()
            repeat(12) { i ->
                val piece = View(this).apply {
                    background = shape(Color.parseColor(colors[i % colors.size]), radiusDp = 3)
                    layoutParams = FrameLayout.LayoutParams(pxOf(9), pxOf(14))
                    x = layer.width * (0.05f + 0.9f * i / 11f)
                    alpha = 0f
                }
                layer.addView(piece)
                ObjectAnimator.ofPropertyValuesHolder(
                    piece,
                    PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, -pxOf(40).toFloat(), h * 0.6f),
                    PropertyValuesHolder.ofFloat(View.ROTATION, 0f, 320f),
                    PropertyValuesHolder.ofFloat(View.ALPHA, 1f, 1f, 0f)
                ).apply {
                    duration = 3400
                    startDelay = (i * 280L) % 2400
                    repeatCount = ValueAnimator.INFINITE
                    interpolator = AccelerateInterpolator()
                    start()
                }
            }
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