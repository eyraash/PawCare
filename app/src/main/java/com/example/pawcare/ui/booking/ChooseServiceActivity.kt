package com.example.pawcare.ui.booking

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pawcare.R
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.Pet
import com.example.pawcare.data.Service
import com.example.pawcare.util.Session

class ChooseServiceActivity : AppCompatActivity() {

    private lateinit var llPets: LinearLayout
    private lateinit var llServices: LinearLayout
    private lateinit var tvBottomLabel: TextView
    private lateinit var tvBottomPrice: TextView

    private var pets: List<Pet> = emptyList()
    private var allServices: List<Service> = emptyList()
    private var requestedServiceId = -1
    private var selectedPet: Pet? = null
    private var selectedService: Service? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_choose_service)
        requestedServiceId = intent.getIntExtra(EXTRA_SERVICE_ID, -1)

        if (android.os.Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        llPets = findViewById(R.id.llPets)
        llServices = findViewById(R.id.llServices)
        tvBottomLabel = findViewById(R.id.tvBottomLabel)
        tvBottomPrice = findViewById(R.id.tvBottomPrice)
        val btnBack = findViewById<TextView>(R.id.btnBack)
        val btnNext = findViewById<TextView>(R.id.btnNext)

        // ----- Gaya -----
        btnBack.background = shape(Color.WHITE, BORDER, 1, 14)
        btnBack.setOnClickListener { finish() }
        btnNext.background = shape(PURPLE, radiusDp = 16)

        // Bar progress: 2 ungu, 2 lavender, hujung bulat
        val llProgress = findViewById<LinearLayout>(R.id.llProgress)
        for (i in 0 until llProgress.childCount) {
            llProgress.getChildAt(i).background =
                shape(if (i < 2) PURPLE else Color.parseColor("#D9D0F0"), radiusDp = 2)
        }

        // Bar bawah: putih, bucu atas bulat
        val r = pxOf(24).toFloat()
        findViewById<View>(R.id.bottomBar).background = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
        }

        val db = AppDatabase.get(this)

        // TEMP untuk test: kalau belum login, guna akaun Aina (id 2). Buang bila dah sambung dengan Login.
        val userId = Session(this).userId.let { if (it == -1) 2 else it }

        db.petDao().getByOwner(userId).observe(this) { list ->
            pets = list
            if (selectedPet == null || list.none { it.petId == selectedPet?.petId }) {
                selectedPet = list.firstOrNull()
            }
            renderPets()
            renderServices()
        }

        db.serviceDao().getActive().observe(this) { list ->
            allServices = list
            renderServices()
        }

        btnNext.setOnClickListener {
            val pet = selectedPet
            val service = selectedService
            when {
                pet == null -> Toast.makeText(this, "Please add a pet first", Toast.LENGTH_SHORT).show()
                service == null -> Toast.makeText(this, "Please choose a service", Toast.LENGTH_SHORT).show()
                else -> {
                    val intent = Intent(this, ChooseSlotActivity::class.java)
                    intent.putExtra(EXTRA_PET_ID, pet.petId)
                    intent.putExtra(EXTRA_PET_NAME, pet.name)
                    intent.putExtra(EXTRA_SERVICE_ID, service.serviceId)
                    intent.putExtra(EXTRA_SERVICE_NAME, service.name)
                    intent.putExtra(EXTRA_PRICE, service.price)
                    startActivity(intent)
                }
            }
        }

        updateBottom()
    }

    /** Chip pet: gambar dalam kotak putih + nama. Yang dipilih lavender dengan border ungu. */
    private fun renderPets() {
        llPets.removeAllViews()
        pets.forEach { pet ->
            val on = pet.petId == selectedPet?.petId

            val chip = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(pxOf(8), pxOf(8), pxOf(20), pxOf(8))
                background = if (on) shape(PURPLE_LIGHT, PURPLE, 2, 18)
                else shape(Color.WHITE, BORDER, 1, 18)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).also { it.marginEnd = pxOf(10) }
                setOnClickListener {
                    selectedPet = pet
                    renderPets()
                    renderServices()
                }
            }

            chip.addView(TextView(this).apply {
                text = if (pet.type == "Cat") "🐱" else "🐶"
                textSize = 22f
                gravity = Gravity.CENTER
                background = shape(Color.WHITE, radiusDp = 12)
                layoutParams = LinearLayout.LayoutParams(pxOf(44), pxOf(44))
            })

            chip.addView(TextView(this).apply {
                text = pet.name
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(TEXT_DARK)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).also { it.marginStart = pxOf(10) }
            })

            llPets.addView(chip)
        }
    }

    /** Kad servis ikut urutan design. Yang pertama dipilih secara automatik. */
    private fun renderServices() {
        val pet = selectedPet
        val filtered = when {
            pet == null -> allServices
            pet.type == "Cat" -> allServices.filter { it.forCats }
            else -> allServices.filter { it.forDogs }
        }.sortedBy { s ->
            val i = ORDER.indexOf(s.name)
            if (i < 0) 99 else i
        }

        if (filtered.none { it.serviceId == selectedService?.serviceId }) {
            selectedService = filtered.firstOrNull()
        }

        // Kalau Home hantar servis tertentu, pilih servis tu (sekali sahaja)
        if (requestedServiceId != -1) {
            filtered.firstOrNull { it.serviceId == requestedServiceId }?.let { selectedService = it }
            if (filtered.isNotEmpty()) requestedServiceId = -1
        }

        llServices.removeAllViews()
        filtered.forEach { s ->
            val on = s.serviceId == selectedService?.serviceId
            val row = LayoutInflater.from(this).inflate(R.layout.item_service, llServices, false)

            row.background = if (on) shape(PURPLE_LIGHT, PURPLE, 2, 18)
            else shape(Color.WHITE, BORDER, 1, 18)

            // Ikon dalam kotak berwarna (warna ikut servis)
            val (icon, tint) = iconFor(s.name)
            val tvIcon = row.findViewById<TextView>(R.id.tvIcon)
            tvIcon.text = icon
            tvIcon.background = shape(tint, radiusDp = 12)

            val tvName = row.findViewById<TextView>(R.id.tvName)
            tvName.text = s.name
            tvName.setTextColor(TEXT_DARK)

            val tvDesc = row.findViewById<TextView>(R.id.tvDesc)
            tvDesc.text = if (s.description.isBlank()) "${s.durationMin} min"
            else "${s.description} · ${s.durationMin} min"
            tvDesc.setTextColor(TEXT_GREY)

            // Harga ungu di kanan
            val tvPrice = row.findViewById<TextView>(R.id.tvPrice)
            tvPrice.text = "RM${s.price.toInt()}"
            tvPrice.setTextColor(PURPLE)

            // Bulatan radio: yang dipilih ada titik ungu di tengah
            row.findViewById<View>(R.id.vRadio).background = if (on) {
                val layers = LayerDrawable(
                    arrayOf(
                        shape(Color.WHITE, PURPLE, 2, oval = true),
                        shape(PURPLE, oval = true)
                    )
                )
                val inset = pxOf(5)
                layers.setLayerInset(1, inset, inset, inset, inset)
                layers
            } else {
                shape(Color.WHITE, BORDER, 2, oval = true)
            }

            row.setOnClickListener {
                selectedService = s
                renderServices()
            }
            llServices.addView(row)
        }
        updateBottom()
    }

    private fun updateBottom() {
        val pet = selectedPet
        val service = selectedService
        if (service == null) {
            tvBottomLabel.text = "Select a service"
            tvBottomPrice.text = ""
        } else {
            tvBottomLabel.text = "${pet?.name ?: ""} · ${service.name}"
            tvBottomPrice.text = "RM${service.price.toInt()}"
        }
    }

    /** Ikon dan warna kotak ikut servis. */
    private fun iconFor(name: String): Pair<String, Int> = when {
        name.contains("Groom", true) -> "✂️" to Color.parseColor("#EFE9FB")
        name.contains("Bath", true) -> "💧" to Color.parseColor("#DDF3EC")
        name.contains("Vet", true) -> "🩺" to Color.parseColor("#E1EBFB")
        name.contains("Vacc", true) -> "💉" to Color.parseColor("#FFE9DA")
        else -> "🐾" to Color.parseColor("#EFE9FB")
    }

    companion object {
        const val EXTRA_PET_ID = "pet_id"
        const val EXTRA_PET_NAME = "pet_name"
        const val EXTRA_SERVICE_ID = "service_id"
        const val EXTRA_SERVICE_NAME = "service_name"
        const val EXTRA_PRICE = "price"

        // Urutan servis seperti dalam design
        private val ORDER = listOf("Full Grooming", "Bath & Dry", "Vet Checkup", "Vaccination")
    }
}