package com.example.pawcare.ui.user

import android.content.Intent
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pawcare.MainActivity
import com.example.pawcare.R
import com.example.pawcare.ui.booking.ChooseServiceActivity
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

/**
 * Bar navigasi bawah untuk semua skrin user – gaya ikut mockup V3:
 * ikon + label, butang "+" ungu terapung di tengah (terus ke Book a slot).
 */
internal fun AppCompatActivity.ownerNav(active: Int) {
    val dp = resources.displayMetrics.density
    fun px(v: Int) = (v * dp).toInt()

    data class NavItem(val id: Int, val dest: Class<*>, val label: String, val icon: Int)
    val items = listOf(
        NavItem(R.id.navHome, MainActivity::class.java, "Home", R.drawable.ic_nav_home),
        NavItem(R.id.navPets, PetsActivity::class.java, "Pets", R.drawable.ic_nav_pets),
        NavItem(R.id.navAdd, ChooseServiceActivity::class.java, "", R.drawable.ic_plus),
        NavItem(R.id.navBookings, MyBookingsActivity::class.java, "Bookings", R.drawable.ic_nav_bookings),
        NavItem(R.id.navProfile, ProfileActivity::class.java, "Profile", R.drawable.ic_nav_profile)
    )

    // Bekas bar: putih dengan garis nipis di atas; jangan potong butang "+" yang terapung
    val bar = findViewById<View>(R.id.navHome).parent as ViewGroup
    bar.setBackgroundResource(R.drawable.bg_owner_nav)
    bar.setPadding(px(4), px(8), px(4), px(10))
    bar.clipChildren = false
    bar.clipToPadding = false
    (bar.parent as? ViewGroup)?.clipChildren = false

    val purple = Color.parseColor("#6750A4")
    val grey = Color.parseColor("#5E5873")

    items.forEach { item ->
        val view = findViewById<TextView>(item.id)
        val on = item.id == active
        view.isSelected = on
        view.stateListAnimator = null

        if (item.id == R.id.navAdd) {
            view.text = ""
            view.setBackgroundResource(R.drawable.bg_owner_nav_add)
            view.elevation = px(8).toFloat()
            view.translationY = -px(18).toFloat()
            view.contentDescription = "Book a slot"
            val plus = ContextCompat.getDrawable(this, item.icon)!!.mutate()
            plus.setBounds(0, 0, px(26), px(26))
            view.setCompoundDrawables(null, plus, null, null)
            view.setPadding(0, px(16), 0, 0)
            (view.layoutParams as? LinearLayout.LayoutParams)?.let { p ->
                p.weight = 0f
                p.width = px(58)
                p.height = px(58)
                p.marginStart = px(6)
                p.marginEnd = px(6)
                view.layoutParams = p
            }
        } else {
            val color = if (on) purple else grey
            view.text = item.label
            view.textSize = 11f
            view.setTextColor(color)
            view.elevation = 0f
            val icon = ContextCompat.getDrawable(this, item.icon)!!.mutate()
            icon.setTint(color)
            icon.setBounds(0, 0, px(24), px(24))
            view.setCompoundDrawables(null, icon, null, null)
            view.compoundDrawablePadding = px(3)
            view.setPadding(0, px(2), 0, 0)
            val ripple = android.util.TypedValue()
            theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, ripple, true)
            view.setBackgroundResource(ripple.resourceId)
        }

        if (!on) {
            view.setOnClickListener {
                val intent = Intent(this, item.dest)
                if (item.id != R.id.navAdd && item.id != R.id.navBookings) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                startActivity(intent)
            }
        }
    }
}
