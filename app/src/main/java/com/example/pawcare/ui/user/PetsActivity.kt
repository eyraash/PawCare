package com.example.pawcare.ui.user

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.pawcare.R
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.BreedApi
import com.example.pawcare.data.Pet
import com.example.pawcare.data.User
import com.example.pawcare.ui.booking.applyNunito
import com.example.pawcare.util.Session
import com.example.pawcare.util.Sound
import com.example.pawcare.util.padForSystemBars
import kotlinx.coroutines.launch

/** My Pets – ikut mockup V3. Maklumat baka diambil LIVE dari TheCatAPI / TheDogAPI. */
class PetsActivity : AppCompatActivity() {
    private var pets = emptyList<Pet>()
    private var filter = "All"
    private val expanded = mutableSetOf<Int>()
    private val filters = mapOf(R.id.filterAll to "All", R.id.filterCats to "Cat", R.id.filterDogs to "Dog")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val session = Session(this)
        if (session.userId == -1 || session.role != User.ROLE_USER) {
            finish()
            return
        }
        filter = savedInstanceState?.getString("filter") ?: "All"
        savedInstanceState?.getIntArray("expanded")?.let { expanded.addAll(it.toList()) }
        enableEdgeToEdge()
        setContentView(R.layout.activity_pets)
        findViewById<View>(R.id.root).padForSystemBars()
        ownerNav(R.id.navPets)
        ownerAction(R.id.btnAddPet) { startActivity(Intent(this, AddPetActivity::class.java)) }
        filters.forEach { (id, species) ->
            ownerAction(id) {
                Sound.tap(this)
                filter = species
                render()
            }
        }
        findViewById<View>(R.id.root).applyNunito()

        AppDatabase.get(this).petDao().getByOwner(session.userId).observe(this) {
            pets = it
            render()
        }
    }

    private fun render() {
        // Chip penapis: dipilih = ungu gelap, lain = putih
        filters.forEach { (id, species) ->
            val chip = findViewById<TextView>(id)
            val on = filter == species
            chip.setBackgroundResource(if (on) R.drawable.bg_pet_chip_on else R.drawable.bg_pet_chip_off)
            chip.setTextColor(getColor(if (on) R.color.white else R.color.body))
        }

        val list = findViewById<LinearLayout>(R.id.petList)
        val visible = pets.filter { filter == "All" || it.type.equals(filter, ignoreCase = true) }
        findViewById<TextView>(R.id.tvEmpty).apply {
            visibility = if (visible.isEmpty()) View.VISIBLE else View.GONE
            text = if (filter == "All") "You haven’t added any pets yet." else "No ${filter.lowercase()}s yet."
        }

        list.removeAllViews()
        visible.forEach { pet -> list.addView(buildCard(pet, list)) }
    }

    private fun buildCard(pet: Pet, parent: LinearLayout): View {
        val row = layoutInflater.inflate(R.layout.item_pet, parent, false)
        val isCat = pet.type.equals("Cat", ignoreCase = true)

        // Gambar: foto sendiri kalau ada, kalau tidak kucing/anjing kartun
        row.findViewById<ImageView>(R.id.ivPetAvatar)
            .setImageResource(if (isCat) R.drawable.ic_pet_cat else R.drawable.ic_pet_dog)
        showOwnerPhoto(row.findViewById(R.id.petPhoto), pet.photoUri)

        row.findViewById<TextView>(R.id.tvPetName).text = pet.name
        row.findViewById<TextView>(R.id.tvPetDetails).text =
            if (pet.breed.isBlank()) pet.type else "${pet.type} · ${pet.breed}"
        row.findViewById<TextView>(R.id.tvPetAge).text = if (pet.age == 1) "1 yr" else "${pet.age} yrs"
        row.findViewById<TextView>(R.id.tvPetWeight).text = formatKg(pet.weightKg)
        row.findViewById<TextView>(R.id.tvPetGender).text = pet.gender

        row.findViewById<View>(R.id.btnEditPet).setOnClickListener {
            startActivity(Intent(this, AddPetActivity::class.java).putExtra(AddPetActivity.EXTRA_PET_ID, pet.petId))
        }

        // ----- Maklumat baka (API) -----
        val toggle = row.findViewById<View>(R.id.btnPetBreedInfo)
        val label = row.findViewById<TextView>(R.id.tvBreedLabel)
        val arrow = row.findViewById<TextView>(R.id.tvBreedArrow)
        val progress = row.findViewById<View>(R.id.pbBreed)
        val details = row.findViewById<TextView>(R.id.tvBreedDescription)
        val source = row.findViewById<TextView>(R.id.tvBreedSource)

        val breedName = pet.breed.ifBlank { pet.type }
        label.text = "$breedName breed info"

        fun loadBreed() {
            progress.visibility = View.VISIBLE
            details.visibility = View.GONE
            source.visibility = View.GONE
            lifecycleScope.launch {
                try {
                    val info = BreedApi.fetch(pet.type, breedName)
                    details.text = info.text
                    source.text = "Live data from ${info.source}"
                    source.visibility = View.VISIBLE
                } catch (e: Exception) {
                    details.text = "Couldn't load breed info. Check your internet connection and tap again."
                    source.visibility = View.GONE
                    expanded.remove(pet.petId)
                    arrow.text = "+"
                }
                progress.visibility = View.GONE
                details.visibility = View.VISIBLE
            }
        }

        fun showBreed() {
            val open = pet.petId in expanded
            arrow.text = if (open) "−" else "+"
            if (open) loadBreed() else {
                details.visibility = View.GONE
                source.visibility = View.GONE
            }
        }

        toggle.setOnClickListener {
            Sound.tap(this)
            if (!expanded.add(pet.petId)) expanded.remove(pet.petId)
            showBreed()
        }
        showBreed()

        row.applyNunito()
        return row
    }

    /** 28.0 -> "28 kg", 4.5 -> "4.5 kg" */
    private fun formatKg(kg: Double): String =
        if (kg % 1.0 == 0.0) "${kg.toInt()} kg" else "$kg kg"

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("filter", filter)
        outState.putIntArray("expanded", expanded.toIntArray())
        super.onSaveInstanceState(outState)
    }
}
