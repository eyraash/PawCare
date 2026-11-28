package com.example.pawcare.ui.user

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.CompoundButton
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import com.example.pawcare.R
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.User
import com.example.pawcare.ui.booking.applyNunito
import com.example.pawcare.ui.auth.LoginActivity
import com.example.pawcare.ui.booking.MyBookingsActivity
import com.example.pawcare.util.Session
import com.example.pawcare.util.Sound
import com.example.pawcare.util.padForSystemBars
import kotlinx.coroutines.launch

class ProfileActivity : AppCompatActivity() {
    private val session by lazy { Session(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (session.userId == -1 || session.role != User.ROLE_USER) {
            finish()
            return
        }
        enableEdgeToEdge()
        setContentView(R.layout.activity_profile_settings)
        findViewById<View>(R.id.root).padForSystemBars()
        ownerNav(R.id.navProfile)
        findViewById<View>(R.id.root).applyNunito()   // font Nunito macam mockup
        ownerAction(R.id.btnEditProfileScreen) { startActivity(Intent(this, EditProfileActivity::class.java)) }
        ownerAction(R.id.btnProfilePets) { startActivity(Intent(this, PetsActivity::class.java)) }
        ownerAction(R.id.btnBookingHistory) {
            startActivity(Intent(this, MyBookingsActivity::class.java)
                .putExtra(MyBookingsActivity.EXTRA_SHOW_HISTORY, true))
        }
        ownerAction(R.id.btnLogout) {
            session.logout()
            startActivity(Intent(this, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            finish()
        }
        findViewById<CompoundButton>(R.id.switchSound).apply {
            isChecked = session.soundOn
            setOnCheckedChangeListener { _, checked ->
                session.soundOn = checked
                if (checked) Sound.tap(this@ProfileActivity)
            }
        }
        findViewById<CompoundButton>(R.id.switchReminders).apply {
            isChecked = session.bookingReminders
            setOnCheckedChangeListener { _, checked -> session.bookingReminders = checked }
        }
        findViewById<CompoundButton>(R.id.switchDarkMode).apply {
            isChecked = session.darkModeRequested
            setOnCheckedChangeListener { _, checked ->
                session.darkModeRequested = checked
                // Tukar tema terus (skrin akan dilukis semula dalam mod gelap/cerah)
                AppCompatDelegate.setDefaultNightMode(
                    if (checked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
                )
                // Buka semula Profile sebagai skrin baru supaya tema baru terus dipakai
                startActivity(Intent(this@ProfileActivity, ProfileActivity::class.java))
                finish()
                overridePendingTransition(0, 0)
            }
        }
        AppDatabase.get(this).petDao().getByOwner(session.userId).observe(this) {
            findViewById<TextView>(R.id.tvPetCount).text = if (it.size == 1) " · 1 pet" else " · ${it.size} pets"
        }
    }

    override fun onResume() {
        super.onResume()
        if (isFinishing) return
        lifecycleScope.launch {
            val user = AppDatabase.get(this@ProfileActivity).userDao().getById(session.userId)
            if (user == null || user.role != User.ROLE_USER) {
                finish()
                return@launch
            }
            findViewById<TextView>(R.id.tvSettingsName).text = user.name
            findViewById<TextView>(R.id.tvSettingsEmail).text = user.email
            val initial = findViewById<TextView>(R.id.tvSettingsInitial)
            initial.text = user.name.take(1).uppercase()
            initial.visibility = if (showOwnerPhoto(findViewById<ImageView>(R.id.settingsPhoto), user.photoUri)) {
                View.GONE
            } else View.VISIBLE
        }
    }
}
