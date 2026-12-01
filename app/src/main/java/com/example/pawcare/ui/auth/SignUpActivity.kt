package com.example.pawcare.ui.auth

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.pawcare.R
import com.example.pawcare.ui.booking.applyNunito
import com.example.pawcare.ui.user.padForOwnerForm
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.User
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.widget.EditText
import android.widget.CheckBox
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import android.widget.Toast
import android.content.Intent
import android.util.Patterns
import java.util.Locale
import com.example.pawcare.ui.user.validOwnerPhone
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException

class SignUpActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Skrin ini sentiasa tema cerah (tak ikut dark mode sistem / user)
        delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_sign_up)
        findViewById<View>(R.id.root).padForOwnerForm()
        findViewById<View>(R.id.root).applyNunito()   // font Nunito macam mockup

        val name = findViewById<EditText>(R.id.etName)
        val email = findViewById<EditText>(R.id.etEmail)
        val phone = findViewById<EditText>(R.id.etPhone)
        val password = findViewById<EditText>(R.id.etPassword)
        val terms = findViewById<CheckBox>(R.id.cbTerms)
        val segments = listOf(R.id.passwordSegment1, R.id.passwordSegment2, R.id.passwordSegment3, R.id.passwordSegment4)
        fun updateStrength(secret: String) {
            val score = if (secret.isBlank()) 0 else if (secret.length < 8) 1 else {
                2 + (if (secret.any(Char::isDigit)) 1 else 0) +
                        (if (secret.any { !it.isLetterOrDigit() && !it.isWhitespace() }) 1 else 0)
            }
            // Warna & label ikut mockup: merah → oren → ungu → hijau
            val colors = listOf("#E5484D", "#F59E0B", "#8B76D6", "#1E6B3A")
            val labels = listOf("Too short", "Weak", "Good", "Strong")
            val color = if (score > 0) Color.parseColor(colors[score - 1]) else Color.parseColor("#E7E3EE")
            segments.forEachIndexed { index, id ->
                findViewById<View>(id).background = GradientDrawable().apply {
                    cornerRadius = 3 * resources.displayMetrics.density
                    setColor(if (index < score) color else Color.parseColor("#E7E3EE"))
                }
            }
            findViewById<TextView>(R.id.tvStrength).apply {
                text = if (score > 0) labels[score - 1] else ""
                setTextColor(color)
            }
        }
        password.doAfterTextChanged { updateStrength(it.toString()) }
        updateStrength("")
        val save = findViewById<TextView>(R.id.btnCreateAccount)
        findViewById<View>(R.id.tvLoginLink).setOnClickListener { finish() }
        findViewById<View>(R.id.btnLegalInfo).setOnClickListener {
            Toast.makeText(this, "The Terms and Privacy Policy page is unavailable in this version.", Toast.LENGTH_LONG).show()
        }
        terms.setOnCheckedChangeListener { _, checked -> if (checked) terms.error = null }
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        save.setOnClickListener {
            val fullName = name.text.toString().trim()
            val address = email.text.toString().trim().lowercase(Locale.ROOT)
            val secret = password.text.toString()
            val phoneNumber = phone.text.toString().trim()
            when {
                fullName.isBlank() -> name.error = "Enter your name"
                !Patterns.EMAIL_ADDRESS.matcher(address).matches() ->
                    email.error = "Enter a valid email address"
                secret.isBlank() || secret.length < 8 -> password.error = "Use at least 8 characters"
                !validOwnerPhone(phoneNumber) -> phone.error = "Enter a valid phone number"
                !terms.isChecked -> terms.error = "Accept the Terms and Privacy Policy to continue"
                else -> {
                    val user = User(
                        name = fullName,
                        email = address,
                        password = secret,
                        phone = phoneNumber,
                        role = User.ROLE_USER
                    )
                    save.isEnabled = false
                    val label = save.text
                    save.text = "Creating account…"
                    lifecycleScope.launch {
                        try {
                            AppDatabase.get(this@SignUpActivity).userDao().insert(user)
                            setResult(RESULT_OK, Intent().putExtra("email", address))
                            Toast.makeText(this@SignUpActivity, "Account created. Please log in.", Toast.LENGTH_SHORT).show()
                            finish()
                        } catch (_: SQLiteConstraintException) {
                            email.error = "This email is already registered"
                        } catch (_: SQLiteException) {
                            Toast.makeText(this@SignUpActivity, "Could not create account", Toast.LENGTH_SHORT).show()
                        } finally {
                            save.isEnabled = true
                            save.text = label
                        }
                    }
                }
            }
        }
    }

}