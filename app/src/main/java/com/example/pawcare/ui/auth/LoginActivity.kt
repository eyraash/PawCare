package com.example.pawcare.ui.auth

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import com.example.pawcare.MainActivity
import com.example.pawcare.R
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.User
import com.example.pawcare.ui.admin.AdminHomeActivity
import com.example.pawcare.util.LightScreens
import com.example.pawcare.util.Session
import com.example.pawcare.work.Reminders
import com.example.pawcare.util.Sound
import com.example.pawcare.util.padForSystemBars
import com.example.pawcare.util.textColor
import com.example.pawcare.util.tint
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import java.util.Locale

/** Login untuk Pet Owner dan Admin (pilih guna tab). */
class LoginActivity : AppCompatActivity() {

    private lateinit var session: Session
    private var adminMode = false
    private var showPassword = false

    private lateinit var tabOwner: TextView
    private lateinit var tabAdmin: TextView
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var cbRemember: CheckBox
    private lateinit var btnLogin: MaterialButton
    private lateinit var rowSignUp: View
    private lateinit var tvAdminNote: View

    private val signUpLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.getStringExtra("email")?.let { email ->
                etEmail.setText(email)
                etPassword.text.clear()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Dark mode ikut pilihan user (suis dalam Profile). Default: cerah.
        AppCompatDelegate.setDefaultNightMode(
            if (Session(this).darkModeRequested) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )
        // Skrin ini sentiasa tema cerah (tak ikut dark mode sistem / user)
        delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO
        super.onCreate(savedInstanceState)
        LightScreens.install(application)   // Login, Sign Up, Forgot & admin kekal cerah
        // BACKGROUND TASK: semakan harian admin (WorkManager, berulang setiap hari)
        Reminders.scheduleDailyCheck(this)
        session = Session(this)

        // Auto-login kalau "Remember me" ditick sebelum ini (SharedPreferences)
        if (session.isLoggedIn) {
            goHome(session.role)
            return
        }

        enableEdgeToEdge()
        setContentView(R.layout.activity_login)
        LightScreens.applyLightWindow(this)
        findViewById<View>(R.id.root).padForSystemBars()

        tabOwner = findViewById(R.id.tabOwner)
        tabAdmin = findViewById(R.id.tabAdmin)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        cbRemember = findViewById(R.id.cbRemember)
        btnLogin = findViewById(R.id.btnLogin)
        rowSignUp = findViewById(R.id.rowSignUp)
        tvAdminNote = findViewById(R.id.tvAdminNote)

        etEmail.setText(session.lastEmail)
        cbRemember.isChecked = true

        tabOwner.setOnClickListener { setMode(false) }
        tabAdmin.setOnClickListener { setMode(true) }

        findViewById<ImageButton>(R.id.btnTogglePassword).setOnClickListener {
            showPassword = !showPassword
            val variation = if (showPassword) InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            else InputType.TYPE_TEXT_VARIATION_PASSWORD
            etPassword.inputType = InputType.TYPE_CLASS_TEXT or variation
            etPassword.setSelection(etPassword.text.length)
        }

        cbRemember.setOnCheckedChangeListener { _, _ -> Sound.tap(this) }
        btnLogin.setOnClickListener { doLogin() }

        findViewById<View>(R.id.tvForgot).setOnClickListener {
            startActivity(Intent(this, ForgotActivity::class.java))
        }
        findViewById<View>(R.id.tvSignUp).setOnClickListener {
            signUpLauncher.launch(Intent(this, SignUpActivity::class.java))
        }

        setMode(false, playSound = false)
    }

    private fun setMode(admin: Boolean, playSound: Boolean = true) {
        adminMode = admin
        if (playSound) Sound.tap(this)
        tabOwner.tint(if (admin) R.color.lavender else R.color.white)
        tabAdmin.tint(if (admin) R.color.white else R.color.lavender)
        tabOwner.textColor(if (admin) R.color.muted else R.color.ink)
        tabAdmin.textColor(if (admin) R.color.ink else R.color.muted)
        btnLogin.text = getString(if (admin) R.string.login_as_admin else R.string.login)
        // Admin: guna username "admin". User: guna email.
        etEmail.hint = if (admin) "Username" else "Email Address"
        etEmail.inputType = if (admin) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_NORMAL
        else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        (etEmail.parent as? ViewGroup)?.getChildAt(0)?.let { icon ->
            if (icon is ImageView) icon.setImageResource(if (admin) R.drawable.ic_nav_profile else R.drawable.ic_mail)
        }
        // Kosongkan medan bila tukar tab (email user tak sesuai untuk admin, dan sebaliknya)
        if (playSound) etEmail.text.clear() else if (admin) etEmail.text.clear()
        rowSignUp.visibility = if (admin) View.GONE else View.VISIBLE
        tvAdminNote.visibility = if (admin) View.VISIBLE else View.GONE
    }

    private fun doLogin() {
        val input = etEmail.text.toString().trim().lowercase(Locale.ROOT)
        val password = etPassword.text.toString()
        if (input.isEmpty() || password.isEmpty()) {
            showError(if (adminMode) "Please enter your username and password" else "Please enter your email and password")
            return
        }
        // Admin taip username sahaja (contoh "admin") → akaun admin@pawcare.com
        val email = if (adminMode && !input.contains('@')) "$input@pawcare.com" else input
        btnLogin.isEnabled = false
        lifecycleScope.launch {
            val user = AppDatabase.get(this@LoginActivity).userDao().login(email, password)
            btnLogin.isEnabled = true
            when {
                user == null -> showError(if (adminMode) "Wrong username or password" else "Wrong email or password")
                adminMode && user.role != User.ROLE_ADMIN -> showError("This is not an admin account")
                !adminMode && user.role == User.ROLE_ADMIN -> showError("Choose the Admin tab to log in as admin")
                else -> {
                    session.login(user, cbRemember.isChecked)
                    Sound.success(this@LoginActivity)
                    goHome(user.role)
                }
            }
        }
    }

    private fun showError(message: String) {
        Sound.error(this)
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun goHome(role: String?) {
        // Pilihan dark mode disimpan ikut akaun user → pakai selepas login
        val dark = role != User.ROLE_ADMIN && Session(this).darkModeRequested
        AppCompatDelegate.setDefaultNightMode(
            if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        val target = if (role == User.ROLE_ADMIN) AdminHomeActivity::class.java else MainActivity::class.java
        startActivity(Intent(this, target))
        finish()
    }
}