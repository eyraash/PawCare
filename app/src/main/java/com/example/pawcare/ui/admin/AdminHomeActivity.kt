package com.example.pawcare.ui.admin

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pawcare.R
import com.example.pawcare.data.Booking
import com.example.pawcare.ui.auth.LoginActivity
import com.example.pawcare.util.DateUtil
import com.example.pawcare.util.Session
import com.example.pawcare.work.Reminders
import com.example.pawcare.util.Sound
import com.example.pawcare.util.padForSystemBars
import com.example.pawcare.util.tint
import com.google.android.material.bottomnavigation.BottomNavigationView

/** A1 · Admin Dashboard */
class AdminHomeActivity : AppCompatActivity() {

    private val vm: AdminViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Bahagian admin sentiasa tema cerah (tak ikut dark mode user)
        delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_admin_home)
        findViewById<View>(R.id.root).padForSystemBars()

        // Notifikasi admin perlukan kebenaran (Android 13+)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        // BACKGROUND TASK: jalankan semakan admin sekali sekarang (hasil keluar sebagai notifikasi)
        Reminders.runCheckNow(this)

        val session = Session(this)
        findViewById<TextView>(R.id.tvHello).text = "Hello, ${session.name.ifBlank { "Admin" }}"
        findViewById<TextView>(R.id.tvToday).text = DateUtil.headerToday()

        findViewById<View>(R.id.btnLogout).setOnClickListener {
            Sound.tap(this)
            session.logout()
            startActivity(Intent(this, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            finish()
        }

        // ---- 4 kad statistik ----
        val statToday = setupStat(R.id.statToday, R.drawable.ic_calendar, R.color.lavender, R.color.purple_text, "Today's bookings")
        val statPending = setupStat(R.id.statPending, R.drawable.ic_clock, R.color.orange_bg, R.color.orange, "Waiting approval")
        val statDone = setupStat(R.id.statDone, R.drawable.ic_check, R.color.green_bg, R.color.green, "Done today")
        val statRevenue = setupStat(R.id.statRevenue, R.drawable.ic_money, R.color.blue_bg, R.color.blue, "Revenue today")

        vm.todayCount.observe(this) { statToday.text = it.toString() }
        vm.pendingCount.observe(this) { statPending.text = it.toString() }
        vm.doneToday.observe(this) { statDone.text = it.toString() }
        vm.revenueToday.observe(this) { statRevenue.text = DateUtil.money(it) }

        listOf(R.id.statToday, R.id.statPending, R.id.statDone).forEach { id ->
            findViewById<View>(id).setOnClickListener { openBookings() }
        }

        // ---- Jadual hari ini ----
        val empty = findViewById<TextView>(R.id.tvEmpty)
        val adapter = ScheduleAdapter { booking ->
            vm.setBookingStatus(booking.bookingId, Booking.CONFIRMED)
            Sound.success(this)
            Toast.makeText(this, "${booking.petName}'s booking approved", Toast.LENGTH_SHORT).show()
        }
        findViewById<RecyclerView>(R.id.rvSchedule).apply {
            layoutManager = LinearLayoutManager(this@AdminHomeActivity)
            this.adapter = adapter
        }
        vm.todaySchedule.observe(this) {
            adapter.submitList(it)
            empty.visibility = if (it.isEmpty()) View.VISIBLE else View.GONE
        }
        findViewById<View>(R.id.tvSeeAll).setOnClickListener { openBookings() }

        AdminNav.setup(this, findViewById<BottomNavigationView>(R.id.bottomNav), R.id.nav_dashboard)
    }

    private fun openBookings() {
        Sound.tap(this)
        startActivity(Intent(this, AdminBookingsActivity::class.java))
        finish()
    }

    /** Isi kad statistik (layout view_stat_card) dan pulangkan TextView nilainya. */
    private fun setupStat(
        id: Int, @DrawableRes icon: Int, @ColorRes bg: Int, @ColorRes fg: Int, label: String
    ): TextView {
        val card = findViewById<View>(id)
        card.findViewById<View>(R.id.iconBox).tint(bg)
        card.findViewById<ImageView>(R.id.ivIcon).apply {
            setImageResource(icon)
            setColorFilter(getColor(fg))
        }
        card.findViewById<TextView>(R.id.tvLabel).text = label
        return card.findViewById(R.id.tvValue)
    }
}
