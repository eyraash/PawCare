package com.example.pawcare

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.Booking
import com.example.pawcare.data.BookingDetail
import com.example.pawcare.data.Pet
import com.example.pawcare.data.Service
import com.example.pawcare.data.User
import com.example.pawcare.ui.auth.LoginActivity
import com.example.pawcare.ui.booking.ChooseServiceActivity
import com.example.pawcare.ui.booking.MyBookingsActivity
import com.example.pawcare.ui.booking.NotificationsActivity
import com.example.pawcare.ui.booking.applyNunito
import com.example.pawcare.ui.booking.shape
import com.example.pawcare.ui.user.PetsActivity
import com.example.pawcare.ui.user.ProfileActivity
import com.example.pawcare.ui.user.ownerAction
import com.example.pawcare.ui.user.ownerNav
import com.example.pawcare.ui.user.showOwnerPhoto
import com.example.pawcare.util.DateUtil
import com.example.pawcare.util.Session
import com.example.pawcare.util.Sound
import com.example.pawcare.util.padForSystemBars
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Home user – ikut mockup V3. */
class MainActivity : AppCompatActivity() {
    private val database by lazy { AppDatabase.get(this) }
    private val session by lazy { Session(this) }
    private var ownerBookings = emptyList<BookingDetail>()
    private var ownerPets = emptyList<Pet>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        findViewById<View>(R.id.root).padForSystemBars()

        if (session.userId == -1 || session.role != User.ROLE_USER) return
        ownerNav(R.id.navHome)
        ownerAction(R.id.btnBook) { Sound.tap(this); book() }
        ownerAction(R.id.btnSeeServices) { book() }
        ownerAction(R.id.btnBookings) { Sound.tap(this); startActivity(Intent(this, MyBookingsActivity::class.java)) }
        ownerAction(R.id.btnPets) { Sound.tap(this); startActivity(Intent(this, PetsActivity::class.java)) }
        ownerAction(R.id.btnProfile) { startActivity(Intent(this, ProfileActivity::class.java)) }
        ownerAction(R.id.homeProfilePhoto) { startActivity(Intent(this, ProfileActivity::class.java)) }
        ownerAction(R.id.btnNotifications) { startActivity(Intent(this, NotificationsActivity::class.java)) }
        // Breed Info: maklumat baka live (API) ada dalam My Pets
        ownerAction(R.id.btnBreedInfo) { Sound.tap(this); startActivity(Intent(this, PetsActivity::class.java)) }

        findViewById<View>(R.id.root).applyNunito()
        renderBooking(ownerBookings)

        database.bookingDao().getByUser(session.userId).observe(this) {
            ownerBookings = it
            renderBooking(it)
        }
        database.petDao().getByOwner(session.userId).observe(this) {
            ownerPets = it
            renderBooking(ownerBookings)
        }
        database.serviceDao().getActive().observe(this) { services ->
            // Tunjuk 2 servis: Full Grooming & Vet Checkup dulu (macam mockup)
            val order = listOf("Full Grooming", "Vet Checkup", "Bath & Dry", "Vaccination")
            val sorted = services.sortedBy { order.indexOf(it.name).let { i -> if (i < 0) 99 else i } }
            listOf(R.id.serviceGrooming, R.id.serviceVet).forEachIndexed { index, id ->
                val card = findViewById<View>(id)
                val service = sorted.getOrNull(index)
                card.visibility = if (service == null) View.GONE else View.VISIBLE
                if (service != null) bindService(card, service)
            }
        }
    }

    private fun bindService(card: View, s: Service) {
        val (icon, bg) = when {
            s.name.contains("Groom", true) -> R.drawable.ic_svc_groom to "#EDE7F8"
            s.name.contains("Bath", true) -> R.drawable.ic_svc_bath to "#DDF3F0"
            s.name.contains("Vet", true) -> R.drawable.ic_svc_vet to "#E2ECFD"
            s.name.contains("Vacc", true) -> R.drawable.ic_svc_vaccine to "#FFEDDC"
            else -> R.drawable.ic_svc_groom to "#EDE7F8"
        }
        card.findViewById<ImageView>(R.id.ivServiceIcon).setImageResource(icon)
        card.findViewById<View>(R.id.serviceIconBox).background =
            shape(android.graphics.Color.parseColor(bg), radiusDp = 15)
        card.findViewById<TextView>(R.id.tvServiceName).text = s.name
        card.findViewById<TextView>(R.id.tvServiceDescription).text =
            if (s.description.isBlank()) "${s.durationMin} min" else "${s.description} · ${s.durationMin} min"
        card.findViewById<TextView>(R.id.tvServicePrice).text = DateUtil.money(s.price)
        card.setOnClickListener { Sound.tap(this); book(s.serviceId) }
    }

    private fun book(serviceId: Int? = null) {
        val intent = Intent(this, ChooseServiceActivity::class.java)
        if (serviceId != null) intent.putExtra(ChooseServiceActivity.EXTRA_SERVICE_ID, serviceId)
        startActivity(intent)
    }

    private fun renderBooking(bookings: List<BookingDetail>) {
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH).format(Date())
        val upcoming = bookings.filter {
            it.status in listOf(Booking.PENDING, Booking.CONFIRMED) && "${it.date} ${it.time}" >= now
        }
        val next = upcoming.minByOrNull { "${it.date} ${it.time}" }

        // Titik merah pada loceng kalau ada booking akan datang
        findViewById<View>(R.id.vNotifDot).visibility = if (upcoming.isEmpty()) View.GONE else View.VISIBLE

        val title = findViewById<TextView>(R.id.tvNextBookingTitle)
        val petLine = findViewById<TextView>(R.id.tvNextPet)
        val whenText = findViewById<TextView>(R.id.tvNextWhen)
        val details = findViewById<TextView>(R.id.tvNextBookingDetails)
        val action = findViewById<TextView>(R.id.tvNextAction)
        val petImage = findViewById<ImageView>(R.id.ivNextPet)
        val card = findViewById<View>(R.id.cardNext)

        if (next == null) {
            title.text = "No upcoming bookings"
            petLine.text = "Book a service when your pet is ready."
            whenText.text = ""
            details.text = "Pick a service and time"
            action.text = "Book  ›"
            petImage.setImageResource(R.drawable.ic_pet_cat)
            card.setOnClickListener { Sound.tap(this); book() }
        } else {
            val pet = ownerPets.firstOrNull { it.name == next.petName }
            title.text = next.serviceName
            petLine.text = if (pet != null && pet.breed.isNotBlank()) "${next.petName} · ${pet.breed}" else next.petName
            petImage.setImageResource(
                if (pet?.type.equals("Dog", ignoreCase = true)) R.drawable.ic_pet_dog else R.drawable.ic_pet_cat
            )
            whenText.text = daysAway(next.date)
            details.text = "${prettyDate(next.date)} · ${DateUtil.timeLabel(next.time)}"
            action.text = if (next.status == Booking.PENDING) "Pending  ›" else "View  ›"
            card.setOnClickListener {
                Sound.tap(this)
                startActivity(
                    Intent(this, MyBookingsActivity::class.java)
                        .putExtra(MyBookingsActivity.EXTRA_FOCUS_BOOKING, next.bookingId)
                )
            }
        }

        // Kotak oren: booking hari ini (kalau user hidupkan reminder dalam Profile)
        val reminder = next?.takeIf { session.bookingReminders && it.date == DateUtil.today() }
        findViewById<View>(R.id.bookingReminder).visibility = if (reminder == null) View.GONE else View.VISIBLE
        findViewById<TextView>(R.id.tvBookingReminder).text = reminder?.let {
            "${it.petName} has an appointment today at ${DateUtil.timeLabel(it.time)}"
        }
        ownerAction(R.id.btnReminderBook) {
            if (reminder != null) startActivity(
                Intent(this, MyBookingsActivity::class.java)
                    .putExtra(MyBookingsActivity.EXTRA_FOCUS_BOOKING, reminder.bookingId)
            )
        }
    }

    /** "Today", "Tomorrow", "In 4 days" */
    private fun daysAway(date: String): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val target = fmt.parse(date) ?: return ""
        val today = fmt.parse(fmt.format(Date())) ?: return ""
        val days = TimeUnit.MILLISECONDS.toDays(target.time - today.time + TimeUnit.HOURS.toMillis(2))
        return when (days) {
            0L -> "Today"
            1L -> "Tomorrow"
            else -> "In $days days"
        }
    }

    private fun prettyDate(date: String): String {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date) ?: return date
        return SimpleDateFormat("EEE, d MMM", Locale.ENGLISH).format(parsed)
    }

    private fun greetingForNow(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Good morning,"
        in 12..18 -> "Good afternoon,"
        else -> "Good evening,"
    }

    override fun onResume() {
        super.onResume()
        if (session.userId == -1 || session.role != User.ROLE_USER) {
            goToLogin()
            return
        }
        renderBooking(ownerBookings)
        findViewById<TextView>(R.id.tvTimeOfDay).text = greetingForNow()
        lifecycleScope.launch {
            val user = database.userDao().getById(session.userId)
            if (user == null || user.role != User.ROLE_USER) {
                session.logout()
                goToLogin()
                return@launch
            }
            findViewById<TextView>(R.id.tvGreeting).text = "Hi, ${user.name.substringBefore(' ')}!"
            val avatar = findViewById<TextView>(R.id.btnProfile)
            val photo = findViewById<ImageView>(R.id.homeProfilePhoto)
            val hasPhoto = showOwnerPhoto(photo, user.photoUri)
            avatar.visibility = if (hasPhoto) View.INVISIBLE else View.VISIBLE
            avatar.text = user.name.take(1).uppercase()
        }
    }

    private fun goToLogin() {
        startActivity(
            Intent(this, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }
}
