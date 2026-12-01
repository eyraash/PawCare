package com.example.pawcare.ui.auth

import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.pawcare.R
import com.example.pawcare.ui.booking.applyNunito
import com.example.pawcare.ui.user.padForOwnerForm

class ForgotActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Skrin ini sentiasa tema cerah (tak ikut dark mode sistem / user)
        delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_forgot)
        findViewById<View>(R.id.root).padForOwnerForm()
        findViewById<View>(R.id.root).applyNunito()   // font Nunito macam mockup

        val email = findViewById<EditText>(R.id.etRecoveryEmail)
        val status = findViewById<TextView>(R.id.tvRecoveryInfo)
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnSendCode).setOnClickListener {
            if (!Patterns.EMAIL_ADDRESS.matcher(email.text.toString().trim()).matches()) {
                email.error = "Enter a valid email address"
            } else {
                status.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
                status.text = "This installation cannot send a reset code. Contact your PawCare administrator."
            }
        }
    }
}