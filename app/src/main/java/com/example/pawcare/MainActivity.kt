package com.example.pawcare

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.Booking
import com.example.pawcare.data.User
import com.example.pawcare.ui.auth.LoginActivity
import com.example.pawcare.ui.booking.ChooseServiceActivity
import com.example.pawcare.ui.booking.MyBookingsActivity
import com.example.pawcare.ui.booking.NotificationsActivity
import com.example.pawcare.ui.user.PetsActivity
import com.example.pawcare.ui.user.ProfileActivity
import com.example.pawcare.ui.user.ownerAction
import com.example.pawcare.ui.user.ownerMessage
import com.example.pawcare.ui.user.ownerNav
import com.example.pawcare.ui.user.showOwnerPhoto
import com.example.pawcare.util.DateUtil
import com.example.pawcare.util.Session
import com.example.pawcare.util.padForSystemBars
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private val database by lazy { AppDatabase.get(this) }
    private val session by lazy { Session(this) }
    private var ownerBookings = emptyList<com.example.pawcare.data.BookingDetail>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        findViewById<View>(R.id.root).padForSystemBars()

        if (session.userId == -1 || session.role != User.ROLE_USER) return
        ownerNav(R.id.navHome)
        ownerAction(R.id.btnBook) { book() }
        ownerAction(R.id.btnSeeServices) { book() }
        ownerAction(R.id.btnBookings) { startActivity(Intent(this, MyBookingsActivity::class.java)) }
        ownerAction(R.id.btnPets) { startActivity(Intent(this, PetsActivity::class.java)) }
        ownerAction(R.id.btnProfile) { startActivity(Intent(this, ProfileActivity::class.java)) }
        ownerAction(R.id.btnNotifications) { startActivity(Intent(this, NotificationsActivity::class.java)) }
        ownerAction(R.id.btnBreedInfo) {
            ownerMessage("Live breed information is unavailable. You can see saved breeds in My Pets.")
            startActivity(Intent(this, PetsActivity::class.java))
        }
        renderBooking(ownerBookings)
        database.bookingDao().getByUser(session.userId).observe(this) {
            ownerBookings = it
            renderBooking(it)
        }
        database.serviceDao().getActive().observe(this) { services ->
            listOf(R.id.serviceGrooming, R.id.serviceVet).forEachIndexed { index, id ->
                val card = findViewById<View>(id)
                val service = services.getOrNull(index)
                card.visibility = if (service == null) View.GONE else View.VISIBLE
                if (service != null) {
                    card.findViewById<TextView>(R.id.tvServiceName).text = service.name
                    card.findViewById<TextView>(R.id.tvServiceDescription).text = "${service.description} · ${service.durationMin} min"
                    card.findViewById<TextView>(R.id.tvServicePrice).text = DateUtil.money(service.price)
                    card.setOnClickListener { book(service.serviceId) }
                }
            }
        }
    }

    private fun book(serviceId: Int? = null) {
        val intent = Intent(this, ChooseServiceActivity::class.java)
        if (serviceId != null) intent.putExtra(ChooseServiceActivity.EXTRA_SERVICE_ID, serviceId)
        startActivity(intent)
    }

    private fun renderBooking(bookings: List<com.example.pawcare.data.BookingDetail>) {
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH).format(Date())
        val next = bookings.filter {
            it.status in listOf(Booking.PENDING, Booking.CONFIRMED) && "${it.date} ${it.time}" >= now
        }.minByOrNull { "${it.date} ${it.time}" }
        findViewById<TextView>(R.id.tvNextBookingTitle).text = next?.serviceName ?: "No upcoming bookings"
        findViewById<TextView>(R.id.tvNextBookingDetails).text = next?.let {
            "${it.petName} · ${DateUtil.pretty(it.date)} · ${DateUtil.timeLabel(it.time)}"
        } ?: "Book a service when your pet is ready."
        val viewBooking = findViewById<View>(R.id.btnViewBooking)
        viewBooking.visibility = if (next == null) View.GONE else View.VISIBLE
        viewBooking.setOnClickListener {
            if (next != null) startActivity(Intent(this, MyBookingsActivity::class.java)
                .putExtra(MyBookingsActivity.EXTRA_FOCUS_BOOKING, next.bookingId))
        }
        val reminder = next?.takeIf { session.bookingReminders && it.date == DateUtil.today() }
        findViewById<View>(R.id.bookingReminder).visibility = if (reminder == null) View.GONE else View.VISIBLE
        findViewById<TextView>(R.id.tvBookingReminder).text = reminder?.let {
            "${it.petName} has an appointment today at ${DateUtil.timeLabel(it.time)}."
        }
        ownerAction(R.id.btnReminderBook) { book() }
    }

    override fun onResume() {
        super.onResume()
        if (session.userId == -1 || session.role != User.ROLE_USER) {
            goToLogin()
            return
        }
        renderBooking(ownerBookings)
        lifecycleScope.launch {
            val user = database.userDao().getById(session.userId)
            if (user == null || user.role != User.ROLE_USER) {
                session.logout()
                goToLogin()
                return@launch
            }
            findViewById<TextView>(R.id.tvGreeting).text = "Hi, ${user.name.substringBefore(' ')}!"
            val avatar = findViewById<Button>(R.id.btnProfile)
            val photo = findViewById<ImageView>(R.id.homeProfilePhoto)
            val hasPhoto = showOwnerPhoto(photo, user.photoUri)
            avatar.visibility = if (hasPhoto) View.INVISIBLE else View.VISIBLE
            avatar.text = user.name.take(1).uppercase()
            photo.setOnClickListener {
                startActivity(Intent(this@MainActivity, ProfileActivity::class.java))
            }
        }
    }

    private fun goToLogin() {
        startActivity(Intent(this, LoginActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }
}
