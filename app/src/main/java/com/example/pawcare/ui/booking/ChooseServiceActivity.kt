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
import android.widget.ImageView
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
        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val btnNext = findViewById<TextView>(R.id.btnNext)

        // ----- Gaya (nilai sebenar dari design) -----
        btnBack.background = shape(Color.WHITE, BORDER, 1.5f, 16)
        btnBack.setOnClickListener { finish() }

        btnNext.background = shape(PURPLE, radiusDp = 18)
        btnNext.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_arrow_next, 0)
        btnNext.compoundDrawablePadding = pxOf(6)

        // Bar progress: 2 ungu, 2 lavender
        val llProgress = findViewById<LinearLayout>(R.id.llProgress)
        for (i in 0 until llProgress.childCount) {
            llProgress.getChildAt(i).background =
                shape(if (i < 2) PURPLE else PROGRESS_OFF, radiusDp = 3)
        }

        // Bar bawah: putih, bucu atas bulat 26
        val r = pxOf(26).toFloat()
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
        findViewById<View>(R.id.main).applyNunito()
    }

    /** Chip pet: tinggi 64, gambar 48 dalam kotak putih. Yang dipilih lavender dengan border ungu 2. */
    private fun renderPets() {
        llPets.removeAllViews()
        pets.forEach { pet ->
            val on = pet.petId == selectedPet?.petId

            val chip = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(pxOf(8), 0, pxOf(16), 0)
                background = if (on) shape(PURPLE_LIGHT, PURPLE, 2, 20)
                else shape(Color.WHITE, BORDER, 1.5f, 20)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, pxOf(64)
                ).also { it.marginEnd = pxOf(10) }
                setOnClickListener {
                    selectedPet = pet
                    renderPets()
                    renderServices()
                }
            }

            val imgRes = petImageRes(pet.type)
            if (imgRes != 0) {
                chip.addView(ImageView(this).apply {
                    setImageResource(imgRes)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    background = shape(Color.WHITE, radiusDp = 16)
                    layoutParams = LinearLayout.LayoutParams(pxOf(48), pxOf(48))
                })
            } else {
                chip.addView(TextView(this).apply {
                    text = if (pet.type == "Cat") "🐱" else "🐶"
                    textSize = 24f
                    gravity = Gravity.CENTER
                    background = shape(Color.WHITE, radiusDp = 16)
                    layoutParams = LinearLayout.LayoutParams(pxOf(48), pxOf(48))
                })
            }

            chip.addView(TextView(this).apply {
                text = pet.name
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(TEXT_DARK)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).also { it.marginStart = pxOf(10) }
            })

            llPets.addView(chip)
        }
        llPets.applyNunito()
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

            row.background = if (on) shape(SELECTED_BG, PURPLE, 2, 20)
            else shape(Color.WHITE, CARD_BORDER, 1.5f, 20)

            // Ikon garisan dalam kotak berwarna (46dp, bucu 15)
            val (iconRes, iconBg) = iconFor(s.name)
            val ivIcon = row.findViewById<ImageView>(R.id.ivIcon)
            ivIcon.setImageResource(iconRes)
            ivIcon.background = shape(iconBg, radiusDp = 15)

            val tvName = row.findViewById<TextView>(R.id.tvName)
            tvName.text = s.name
            tvName.setTextColor(TEXT_DARK)

            val tvDesc = row.findViewById<TextView>(R.id.tvDesc)
            tvDesc.text = if (s.description.isBlank()) "${s.durationMin} min"
            else "${s.description} · ${s.durationMin} min"
            tvDesc.setTextColor(TEXT_GREY)

            val tvPrice = row.findViewById<TextView>(R.id.tvPrice)
            tvPrice.text = "RM${s.price.toInt()}"
            tvPrice.setTextColor(PURPLE_TEXT)

            // Radio: dipilih = cincin ungu tebal 6 dengan tengah putih; tidak = cincin lavender 2
            row.findViewById<View>(R.id.vRadio).background = if (on) {
                val layers = LayerDrawable(
                    arrayOf(
                        shape(PURPLE, oval = true),
                        shape(Color.WHITE, oval = true)
                    )
                )
                val inset = pxOf(6)
                layers.setLayerInset(1, inset, inset, inset, inset)
                layers
            } else {
                shape(Color.WHITE, RING, 2, oval = true)
            }

            row.setOnClickListener {
                selectedService = s
                renderServices()
            }
            llServices.addView(row)
        }
        llServices.applyNunito()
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

    /** Ikon (drawable) dan warna latar kotak ikon ikut servis. */
    private fun iconFor(name: String): Pair<Int, Int> = when {
        name.contains("Groom", true) -> R.drawable.ic_svc_groom to Color.parseColor("#EDE7F8")
        name.contains("Bath", true) -> R.drawable.ic_svc_bath to Color.parseColor("#DDF3F0")
        name.contains("Vet", true) -> R.drawable.ic_svc_vet to Color.parseColor("#E2ECFD")
        name.contains("Vacc", true) -> R.drawable.ic_svc_vaccine to Color.parseColor("#FFEDDC")
        else -> R.drawable.ic_svc_groom to Color.parseColor("#EDE7F8")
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