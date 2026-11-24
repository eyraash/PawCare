package com.example.pawcare.ui.admin

import android.app.Activity
import android.content.Intent
import com.example.pawcare.R
import com.example.pawcare.util.Sound
import com.google.android.material.bottomnavigation.BottomNavigationView

/** Bottom navigation yang sama untuk 4 skrin utama admin. */
object AdminNav {
    fun setup(activity: Activity, nav: BottomNavigationView, currentItem: Int) {
        nav.selectedItemId = currentItem
        nav.setOnItemSelectedListener { item ->
            if (item.itemId == currentItem) return@setOnItemSelectedListener true
            val target = when (item.itemId) {
                R.id.nav_dashboard -> AdminHomeActivity::class.java
                R.id.nav_bookings -> AdminBookingsActivity::class.java
                R.id.nav_services -> AdminServicesActivity::class.java
                else -> AdminSlotsActivity::class.java
            }
            Sound.tap(activity)
            activity.startActivity(Intent(activity, target).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION))
            activity.finish()
            true
        }
    }
}
