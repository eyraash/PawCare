package com.example.pawcare.ui.user

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.pawcare.R
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.User
import com.example.pawcare.ui.booking.applyNunito
import com.example.pawcare.util.Session

import kotlinx.coroutines.launch
import java.util.Locale

class EditProfileActivity : AppCompatActivity() {
    private var photoUri: String? = null
    private var loaded = false
    private val photoPicker = ownerPhotoPicker { uri ->
        photoUri = uri
        showOwnerPhoto(findViewById(R.id.editProfilePhoto), uri)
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
        setContentView(R.layout.activity_profile)
        findViewById<View>(R.id.root).padForOwnerForm()
        findViewById<View>(R.id.root).applyNunito()   // font Nunito macam mockup
        val name = findViewById<EditText>(R.id.etName)
        val email = findViewById<EditText>(R.id.tvProfileEmail)
        val phone = findViewById<EditText>(R.id.etPhone)
        val address = findViewById<EditText>(R.id.etAddress)
        val photo = findViewById<ImageView>(R.id.editProfilePhoto)
        val photoButton = findViewById<View>(R.id.btnProfilePhoto)
        val save = findViewById<TextView>(R.id.btnSaveProfile)
        val dao = AppDatabase.get(this).userDao()
        ownerAction(R.id.btnBack) { finish() }
        ownerAction(R.id.btnChangePassword) { ownerMessage("Change password is unavailable in this version.") }
        photoButton.setOnClickListener { photoPicker.launch(arrayOf("image/*")) }
        save.isEnabled = false
        photoButton.isEnabled = false

        lifecycleScope.launch {
            val user = dao.getById(ownerId)
            if (user == null || user.role != User.ROLE_USER) {
                finish()
                return@launch
            }
            if (savedInstanceState?.getBoolean("profile_loaded") != true) {
                name.setText(user.name)
                email.setText(user.email)
                phone.setText(user.phone)
                address.setText(user.address)
                photoUri = user.photoUri
            } else {
                photoUri = savedInstanceState.getString("photo_uri")
            }
            findViewById<TextView>(R.id.tvProfileInitial).text = user.name.take(1).uppercase()
            showOwnerPhoto(photo, photoUri)
            loaded = true
            save.isEnabled = true
            photoButton.isEnabled = true
        }

        save.setOnClickListener {
            val fullName = name.text.toString().trim()
            val emailAddress = email.text.toString().trim().lowercase(Locale.ROOT)
            val phoneNumber = phone.text.toString().trim()
            when {
                fullName.isEmpty() -> { name.error = "Enter your name"; return@setOnClickListener }
                !Patterns.EMAIL_ADDRESS.matcher(emailAddress).matches() -> {
                    email.error = "Enter a valid email address"
                    return@setOnClickListener
                }
                phoneNumber.isNotEmpty() && !validOwnerPhone(phoneNumber) -> {
                    phone.error = "Enter a valid phone number"
                    return@setOnClickListener
                }
            }
            val pickupAddress = address.text.toString().trim()
            val selectedPhoto = photoUri
            save.isEnabled = false
            photoButton.isEnabled = false
            save.text = "Saving…"
            lifecycleScope.launch {
                try {
                    if (dao.updateProfile(ownerId, fullName, emailAddress, phoneNumber, pickupAddress, selectedPhoto) == 1) {
                        session.refreshProfile(fullName, emailAddress)
                        ownerMessage("Profile saved")
                        finish()
                    } else {
                        ownerMessage("Could not save profile")
                    }
                } catch (_: SQLiteConstraintException) {
                    email.error = "This email is already registered"
                } catch (_: SQLiteException) {
                    ownerMessage("Could not save profile. Please try again.")
                } finally {
                    save.text = "Save Changes"
                    save.isEnabled = true
                    photoButton.isEnabled = true
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("profile_loaded", loaded)
        outState.putString("photo_uri", photoUri)
        super.onSaveInstanceState(outState)
    }
}
