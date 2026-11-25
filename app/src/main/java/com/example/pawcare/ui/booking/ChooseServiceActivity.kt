package com.example.pawcare.ui.booking

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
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

        btnBack.background = shape(Color.WHITE, BORDER, 1, 20)
        btnBack.setOnClickListener { finish() }
        btnNext.background = shape(PURPLE, radiusDp = 14)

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

    /** Chip pet: yang dipilih ada border ungu. */
    private fun renderPets() {
        llPets.removeAllViews()
        pets.forEach { pet ->
            val on = pet.petId == selectedPet?.petId
            val emoji = if (pet.type == "Cat") "🐱" else "🐶"
            val chip = TextView(this).apply {
                text = "$emoji  ${pet.name}"
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (on) PURPLE else TEXT_DARK)
                setPadding(pxOf(18), pxOf(12), pxOf(18), pxOf(12))
                background = if (on) shape(PURPLE_LIGHT, PURPLE, 2, 14)
                else shape(Color.WHITE, BORDER, 1, 14)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).also { it.marginEnd = pxOf(8) }
                setOnClickListener {
                    selectedPet = pet
                    renderPets()
                    renderServices()
                }
            }
            llPets.addView(chip)
        }
    }

    /** Kad servis: tapis ikut jenis pet, yang dipilih ada border ungu. */
    private fun renderServices() {
        val pet = selectedPet
        val filtered = when {
            pet == null -> allServices
            pet.type == "Cat" -> allServices.filter { it.forCats }
            else -> allServices.filter { it.forDogs }
        }
        if (filtered.none { it.serviceId == selectedService?.serviceId }) selectedService = null
        if (requestedServiceId != -1) {
            selectedService = filtered.firstOrNull { it.serviceId == requestedServiceId }
            if (filtered.isNotEmpty()) requestedServiceId = -1
        }

        llServices.removeAllViews()
        filtered.forEach { s ->
            val on = s.serviceId == selectedService?.serviceId
            val row = LayoutInflater.from(this).inflate(R.layout.item_service, llServices, false)

            row.background = if (on) shape(PURPLE_LIGHT, PURPLE, 2, 16)
            else shape(Color.WHITE, BORDER, 1, 16)

            val tvIcon = row.findViewById<TextView>(R.id.tvIcon)
            tvIcon.text = iconFor(s.name)
            tvIcon.background = shape(PURPLE_LIGHT, radiusDp = 12)

            row.findViewById<TextView>(R.id.tvName).text = s.name
            row.findViewById<TextView>(R.id.tvDesc).text =
                if (s.description.isBlank()) "${s.durationMin} min"
                else "${s.description} · ${s.durationMin} min"
            row.findViewById<TextView>(R.id.tvPrice).text = "RM${s.price.toInt()}"

            row.findViewById<View>(R.id.vRadio).background = if (on) shape(PURPLE, PURPLE, 1, oval = true)
            else shape(Color.WHITE, BORDER, 2, oval = true)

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

    private fun iconFor(name: String): String = when {
        name.contains("Groom", true) -> "✂️"
        name.contains("Bath", true) -> "🛁"
        name.contains("Vet", true) -> "🩺"
        name.contains("Vacc", true) -> "💉"
        else -> "🐾"
    }

    companion object {
        const val EXTRA_PET_ID = "pet_id"
        const val EXTRA_PET_NAME = "pet_name"
        const val EXTRA_SERVICE_ID = "service_id"
        const val EXTRA_SERVICE_NAME = "service_name"
        const val EXTRA_PRICE = "price"
    }
}