package com.example.pawcare.ui.user

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.pawcare.R
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.Pet
import com.example.pawcare.data.User
import com.example.pawcare.util.Session
import com.example.pawcare.util.padForSystemBars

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
                filter = species
                render()
            }
        }
        AppDatabase.get(this).petDao().getByOwner(session.userId).observe(this) {
            pets = it
            render()
        }
    }

    private fun render() {
        filters.forEach { (id, species) ->
            val button = findViewById<TextView>(id)
            val selected = filter == species
            button.isSelected = selected
            button.setBackgroundResource(if (selected) R.drawable.pc_primary else R.drawable.pc_input)
            button.setTextColor(getColor(if (selected) R.color.white else R.color.ink))
        }
        val list = findViewById<LinearLayout>(R.id.petList)
        val visible = pets.filter { filter == "All" || it.type.equals(filter, ignoreCase = true) }
        findViewById<TextView>(R.id.tvEmpty).apply {
            visibility = if (visible.isEmpty()) View.VISIBLE else View.GONE
            text = if (filter == "All") "You haven’t added any pets yet." else "No ${filter.lowercase()}s yet."
        }
        list.removeAllViews()
        visible.forEach { pet ->
            val row = layoutInflater.inflate(R.layout.item_pet, list, false)
            val icon = row.findViewById<TextView>(R.id.tvPetIcon)
            icon.text = if (pet.type.equals("Cat", true)) "🐱" else "🐶"
            val photo = row.findViewById<ImageView>(R.id.petPhoto)
            if (showOwnerPhoto(photo, pet.photoUri)) icon.visibility = View.GONE
            row.findViewById<TextView>(R.id.tvPetName).text = pet.name
            row.findViewById<TextView>(R.id.tvPetDetails).text = "${pet.type} · ${pet.breed}"
            row.findViewById<TextView>(R.id.tvPetAge).text = "${pet.age} years"
            row.findViewById<TextView>(R.id.tvPetWeight).text = "${pet.weightKg} kg"
            row.findViewById<TextView>(R.id.tvPetGender).text = pet.gender
            row.findViewById<View>(R.id.btnEditPet).setOnClickListener {
                startActivity(Intent(this, AddPetActivity::class.java).putExtra(AddPetActivity.EXTRA_PET_ID, pet.petId))
            }
            val details = row.findViewById<TextView>(R.id.tvBreedDescription)
            val toggle = row.findViewById<TextView>(R.id.btnPetBreedInfo)
            fun showBreed() {
                val open = pet.petId in expanded
                details.visibility = if (open) View.VISIBLE else View.GONE
                toggle.text = "${pet.breed} breed info  ${if (open) "−" else "+"}"
            }
            toggle.setOnClickListener {
                if (!expanded.add(pet.petId)) expanded.remove(pet.petId)
                showBreed()
            }
            showBreed()
            list.addView(row)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("filter", filter)
        outState.putIntArray("expanded", expanded.toIntArray())
        super.onSaveInstanceState(outState)
    }
}
