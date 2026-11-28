package com.example.pawcare.ui.admin

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pawcare.R
import com.example.pawcare.util.Sound
import com.example.pawcare.util.padForSystemBars
import com.google.android.material.bottomnavigation.BottomNavigationView

/** A4 · Slots & Staff. Perubahan disimpan terus ke database. */
class AdminSlotsActivity : AppCompatActivity() {

    private val vm: AdminViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Bahagian admin sentiasa tema cerah (tak ikut dark mode user)
        delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_admin_slots)
        findViewById<View>(R.id.root).padForSystemBars()

        // Tarikh
        val dateAdapter = DateAdapter(vm.days) { d ->
            Sound.tap(this)
            vm.selectDate(d)
        }
        findViewById<RecyclerView>(R.id.rvDates).apply {
            layoutManager = LinearLayoutManager(this@AdminSlotsActivity, LinearLayoutManager.HORIZONTAL, false)
            adapter = dateAdapter
        }
        vm.selectedDate.observe(this) { dateAdapter.selected = it }

        // Slot masa
        val slotAdapter = SlotAdapter { slot ->
            if (slot.booked) {
                Sound.error(this)
                Toast.makeText(this, "This slot is already booked", Toast.LENGTH_SHORT).show()
            } else {
                if (slot.closed) Sound.success(this) else Sound.tap(this)
                vm.toggleSlot(slot)
            }
        }
        findViewById<RecyclerView>(R.id.rvSlots).apply {
            layoutManager = GridLayoutManager(this@AdminSlotsActivity, 3)
            adapter = slotAdapter
            isNestedScrollingEnabled = false
        }
        vm.slots.observe(this) { slotAdapter.submit(it) }

        // Staff
        val staffAdapter = StaffAdapter { member ->
            Sound.tap(this)
            vm.toggleStaff(member)
        }
        findViewById<RecyclerView>(R.id.rvStaff).apply {
            layoutManager = GridLayoutManager(this@AdminSlotsActivity, 3)
            adapter = staffAdapter
            isNestedScrollingEnabled = false
        }
        vm.staff.observe(this) { staffAdapter.submit(it) }

        AdminNav.setup(this, findViewById<BottomNavigationView>(R.id.bottomNav), R.id.nav_slots)
    }
}
