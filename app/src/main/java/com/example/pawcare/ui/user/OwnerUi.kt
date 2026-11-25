package com.example.pawcare.ui.user

import android.content.Intent
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pawcare.MainActivity
import com.example.pawcare.R
import com.example.pawcare.ui.booking.MyBookingsActivity

internal fun View.padForOwnerForm() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val padding = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
        view.setPadding(padding.left, padding.top, padding.right, padding.bottom)
        insets
    }
}

internal fun validOwnerPhone(phone: String): Boolean =
    phone.matches(Regex("""\+?[0-9() .-]+""")) && phone.count(Char::isDigit) in 7..15

internal fun AppCompatActivity.ownerAction(id: Int, action: () -> Unit) {
    findViewById<View>(id).setOnClickListener { action() }
}

internal fun AppCompatActivity.ownerMessage(message: String) {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

internal fun AppCompatActivity.ownerNav(active: Int) {
    val destinations = mapOf(
        R.id.navHome to MainActivity::class.java,
        R.id.navPets to PetsActivity::class.java,
        R.id.navAdd to AddPetActivity::class.java,
        R.id.navBookings to MyBookingsActivity::class.java,
        R.id.navProfile to ProfileActivity::class.java
    )
    destinations.forEach { (id, destination) ->
        val view = findViewById<View>(id)
        view.isSelected = id == active
        if (id == R.id.navAdd) {
            view.elevation = 6 * resources.displayMetrics.density
            (view.layoutParams as? android.widget.LinearLayout.LayoutParams)?.let { params ->
                params.weight = 0f
                params.width = (52 * resources.displayMetrics.density).toInt()
                view.layoutParams = params
            }
        } else {
            view.stateListAnimator = null
            view.elevation = 0f
            val ripple = android.util.TypedValue()
            theme.resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)
            view.setBackgroundResource(ripple.resourceId)
        }
        if (id != active) {
            view.setOnClickListener {
                val intent = Intent(this, destination)
                if (id != R.id.navAdd && id != R.id.navBookings) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                startActivity(intent)
            }
        }
    }
}
