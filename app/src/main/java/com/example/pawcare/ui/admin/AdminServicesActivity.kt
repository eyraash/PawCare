package com.example.pawcare.ui.admin

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.pawcare.R
import com.example.pawcare.util.Sound
import com.example.pawcare.util.padForSystemBars
import com.google.android.material.bottomnavigation.BottomNavigationView

/** A3 · Manage Services */
class AdminServicesActivity : AppCompatActivity() {

    private val vm: AdminViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Bahagian admin sentiasa tema cerah (tak ikut dark mode user)
        delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_admin_services)
        findViewById<View>(R.id.root).padForSystemBars()

        val adapter = ServiceAdapter(
            onEdit = { s ->
                Sound.tap(this)
                startActivity(Intent(this, AddServiceActivity::class.java)
                    .putExtra(AddServiceActivity.EXTRA_SERVICE_ID, s.serviceId))
            },
            onToggle = { s, on ->
                if (on) Sound.success(this) else Sound.tap(this)
                vm.setServiceActive(s.serviceId, on)
            }
        )
        findViewById<RecyclerView>(R.id.rvServices).apply {
            layoutManager = LinearLayoutManager(this@AdminServicesActivity)
            this.adapter = adapter
        }
        vm.services.observe(this) { adapter.submitList(it) }

        val activeCount = findViewById<TextView>(R.id.tvActiveCount)
        vm.activeServiceCount.observe(this) { activeCount.text = "$it active" }

        findViewById<View>(R.id.btnAddService).setOnClickListener {
            Sound.tap(this)
            startActivity(Intent(this, AddServiceActivity::class.java))
        }

        AdminNav.setup(this, findViewById<BottomNavigationView>(R.id.bottomNav), R.id.nav_services)
    }
}
