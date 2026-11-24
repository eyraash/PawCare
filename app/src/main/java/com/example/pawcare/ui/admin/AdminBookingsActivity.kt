package com.example.pawcare.ui.admin

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pawcare.R
import com.example.pawcare.data.Booking
import com.example.pawcare.data.BookingDetail
import com.example.pawcare.util.Sound
import com.example.pawcare.util.padForSystemBars
import com.example.pawcare.util.textColor
import com.example.pawcare.util.tint
import com.google.android.material.bottomnavigation.BottomNavigationView

/** A2 · Manage Bookings */
class AdminBookingsActivity : AppCompatActivity() {

    private val vm: AdminViewModel by viewModels()
    private var all: List<BookingDetail> = emptyList()
    private var filter = "All"
    private var query = ""

    private lateinit var adapter: BookingAdapter
    private lateinit var empty: TextView
    private lateinit var chips: Map<String, TextView>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_admin_bookings)
        findViewById<View>(R.id.root).padForSystemBars()

        empty = findViewById(R.id.tvEmpty)
        adapter = BookingAdapter(
            onAction = { b, status ->
                vm.setBookingStatus(b.bookingId, status)
                if (status == Booking.REJECTED) Sound.error(this) else Sound.success(this)
                Toast.makeText(this, "${b.petName}: $status", Toast.LENGTH_SHORT).show()
            },
            onReschedule = {
                Sound.tap(this)
                startActivity(Intent(this, AdminSlotsActivity::class.java))
                finish()
            }
        )
        findViewById<RecyclerView>(R.id.rvBookings).apply {
            layoutManager = LinearLayoutManager(this@AdminBookingsActivity)
            adapter = this@AdminBookingsActivity.adapter
        }

        chips = mapOf(
            "All" to findViewById(R.id.chipAll),
            Booking.PENDING to findViewById(R.id.chipPending),
            Booking.CONFIRMED to findViewById(R.id.chipConfirmed),
            Booking.DONE to findViewById(R.id.chipDone)
        )
        chips.forEach { (key, chip) ->
            chip.setOnClickListener {
                Sound.tap(this)
                filter = key
                render()
            }
        }

        findViewById<EditText>(R.id.etSearch).doAfterTextChanged {
            query = it?.toString()?.trim().orEmpty()
            render()
        }

        vm.allBookings.observe(this) {
            all = it
            render()
        }

        AdminNav.setup(this, findViewById<BottomNavigationView>(R.id.bottomNav), R.id.nav_bookings)
    }

    private fun render() {
        chips.forEach { (key, chip) ->
            val on = key == filter
            chip.tint(if (on) R.color.ink else R.color.white)
            chip.textColor(if (on) R.color.white else R.color.body)
        }
        val list = all.filter { b ->
            (filter == "All" || b.status == filter) &&
                    (query.isEmpty() ||
                            b.petName.contains(query, ignoreCase = true) ||
                            b.ownerName.contains(query, ignoreCase = true) ||
                            b.serviceName.contains(query, ignoreCase = true))
        }
        adapter.submitList(list)
        empty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }
}
