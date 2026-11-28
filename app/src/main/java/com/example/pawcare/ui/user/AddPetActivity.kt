package com.example.pawcare.ui.user

import android.content.Intent
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.pawcare.R
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.Pet
import com.example.pawcare.data.User
import com.example.pawcare.ui.booking.applyNunito
import com.example.pawcare.util.Session

import kotlinx.coroutines.launch

class AddPetActivity : AppCompatActivity() {
    private var photoUri: String? = null
    private var loaded = false
    private val photoPicker = ownerPhotoPicker { uri ->
        photoUri = uri
        updatePhoto(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val session = Session(this)
        val ownerId = session.userId
        if (ownerId == -1 || session.role != User.ROLE_USER) {
            finish()
            return
        }
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_pet)
        findViewById<View>(R.id.root).padForOwnerForm()
        findViewById<View>(R.id.root).applyNunito()   // font Nunito macam mockup

        val name = findViewById<EditText>(R.id.etPetName)
        val species = findViewById<RadioGroup>(R.id.petSpecies)
        val breed = findViewById<AutoCompleteTextView>(R.id.etBreed)
        val age = findViewById<EditText>(R.id.etAge)
        val weight = findViewById<EditText>(R.id.etWeight)
        val gender = findViewById<RadioGroup>(R.id.petGender)
        val save = findViewById<TextView>(R.id.btnSavePet)
        val photoButton = findViewById<View>(R.id.btnPetPhoto)
        val dao = AppDatabase.get(this).petDao()
        val petId = intent.getIntExtra(EXTRA_PET_ID, 0)
        photoUri = savedInstanceState?.getString("photo_uri")
        updatePhoto(photoUri)
        ownerAction(R.id.btnBack) { finish() }
        photoButton.setOnClickListener { photoPicker.launch(arrayOf("image/*")) }

        fun breedsFor(id: Int) = if (id == R.id.petDog) DOG_BREEDS else CAT_BREEDS
        fun bindBreeds(id: Int) {
            breed.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, breedsFor(id)))
        }
        val restoredSpecies = savedInstanceState?.getInt("species", R.id.petCat) ?: R.id.petCat
        species.check(restoredSpecies)
        bindBreeds(restoredSpecies)
        species.setOnCheckedChangeListener { _, id ->
            bindBreeds(id)
            if (breed.text.toString() !in breedsFor(id)) breed.setText("", false)
        }
        breed.setOnClickListener { breed.showDropDown() }

        if (petId != 0) {
            findViewById<TextView>(R.id.tvPetFormTitle).text = "Edit Pet"
            save.isEnabled = false
            photoButton.isEnabled = false
            lifecycleScope.launch {
                val pet = dao.getOwnedPet(petId, ownerId)
                if (pet == null) {
                    ownerMessage("Pet unavailable")
                    finish()
                    return@launch
                }
                if (savedInstanceState?.getBoolean("pet_loaded") != true) {
                    name.setText(pet.name)
                    species.check(if (pet.type.equals("Dog", true)) R.id.petDog else R.id.petCat)
                    breed.setText(pet.breed, false)
                    age.setText(pet.age.toString())
                    weight.setText(pet.weightKg.toString())
                    when {
                        pet.gender.equals("Female", true) -> gender.check(R.id.petFemale)
                        pet.gender.equals("Male", true) -> gender.check(R.id.petMale)
                    }
                    photoUri = savedInstanceState?.getString("photo_uri") ?: pet.photoUri
                    updatePhoto(photoUri)
                }
                loaded = true
                save.isEnabled = true
                photoButton.isEnabled = true
            }
        }

        save.setOnClickListener {
            val petName = name.text.toString().trim()
            val petType = if (species.checkedRadioButtonId == R.id.petDog) "Dog" else "Cat"
            val petBreed = breed.text.toString().trim()
            val petAge = age.text.toString().trim().toIntOrNull()
            val petWeight = weight.text.toString().trim().replace(',', '.').toDoubleOrNull()
            val petGender = when (gender.checkedRadioButtonId) {
                R.id.petFemale -> "Female"
                R.id.petMale -> "Male"
                else -> null
            }
            when {
                petName.isBlank() -> name.error = "Enter your pet's name"
                petBreed.isBlank() -> breed.error = "Choose or enter a breed"
                petAge == null || petAge < 0 -> age.error = "Enter age in whole years"
                petWeight == null || !petWeight.isFinite() || petWeight <= 0 ->
                    weight.error = "Enter a weight greater than zero"
                petGender == null -> ownerMessage("Select your pet's gender")
                else -> {
                    val pet = Pet(petId, ownerId, petName, petType, petBreed, petAge, petWeight, petGender, photoUri)
                    save.isEnabled = false
                    photoButton.isEnabled = false
                    save.text = "Saving…"
                    lifecycleScope.launch {
                        try {
                            if (petId == 0) dao.insert(pet) else dao.update(pet)
                            startActivity(Intent(this@AddPetActivity, PetsActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
                            finish()
                        } catch (_: SQLiteException) {
                            ownerMessage("Could not save your pet. Please try again.")
                        } finally {
                            save.text = "Save Pet"
                            save.isEnabled = true
                            photoButton.isEnabled = true
                        }
                    }
                }
            }
        }
    }

    private fun updatePhoto(uri: String?) {
        val hasPhoto = showOwnerPhoto(findViewById<ImageView>(R.id.petFormPhoto), uri)
        // Tiada gambar: bulatan putus-putus + ikon kamera. Ada gambar: butang jadi lutsinar di atas gambar.
        findViewById<TextView>(R.id.btnPetPhoto).apply {
            text = if (hasPhoto) "" else "Photo"
            setBackgroundResource(if (hasPhoto) android.R.color.transparent else R.drawable.bg_pet_photo)
            setCompoundDrawablesWithIntrinsicBounds(0, if (hasPhoto) 0 else R.drawable.ic_camera, 0, 0)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("pet_loaded", loaded)
        outState.putString("photo_uri", photoUri)
        findViewById<RadioGroup>(R.id.petSpecies)?.let { outState.putInt("species", it.checkedRadioButtonId) }
        super.onSaveInstanceState(outState)
    }

    companion object {
        const val EXTRA_PET_ID = "pet_id"
        private val CAT_BREEDS = listOf("Persian", "British Shorthair", "Maine Coon", "Ragdoll", "Siamese", "Mixed", "Other")
        private val DOG_BREEDS = listOf("Golden Retriever", "Labrador Retriever", "Poodle", "Shih Tzu", "Beagle", "Mixed", "Other")
    }
}
