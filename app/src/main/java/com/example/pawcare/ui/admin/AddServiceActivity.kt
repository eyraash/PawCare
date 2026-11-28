package com.example.pawcare.ui.admin

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import com.example.pawcare.R
import com.example.pawcare.data.Service
import com.example.pawcare.util.Sound
import com.example.pawcare.util.padForSystemBars
import com.example.pawcare.util.textColor
import com.example.pawcare.util.tint
import com.google.android.material.materialswitch.MaterialSwitch
import kotlinx.coroutines.launch

/** A5 · Add / Edit Service. Hantar EXTRA_SERVICE_ID untuk mod edit. */
class AddServiceActivity : AppCompatActivity() {

    private val vm: AdminViewModel by viewModels()

    private var editing: Service? = null
    private var minutes = 30
    private var forCats = true
    private var forDogs = true

    private lateinit var etName: EditText
    private lateinit var etPrice: EditText
    private lateinit var etDesc: EditText
    private lateinit var tvMinutes: TextView
    private lateinit var chipCats: TextView
    private lateinit var chipDogs: TextView
    private lateinit var swActive: MaterialSwitch

    override fun onCreate(savedInstanceState: Bundle?) {
        // Bahagian admin sentiasa tema cerah (tak ikut dark mode user)
        delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_service)
        findViewById<View>(R.id.root).padForSystemBars()

        etName = findViewById(R.id.etName)
        etPrice = findViewById(R.id.etPrice)
        etDesc = findViewById(R.id.etDesc)
        tvMinutes = findViewById(R.id.tvMinutes)
        chipCats = findViewById(R.id.chipCats)
        chipDogs = findViewById(R.id.chipDogs)
        swActive = findViewById(R.id.swActive)

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.btnMinus).setOnClickListener {
            Sound.tap(this); minutes = (minutes - 10).coerceAtLeast(10); renderMinutes()
        }
        findViewById<View>(R.id.btnPlus).setOnClickListener {
            Sound.tap(this); minutes = (minutes + 10).coerceAtMost(240); renderMinutes()
        }
        chipCats.setOnClickListener { Sound.tap(this); forCats = !forCats; renderChips() }
        chipDogs.setOnClickListener { Sound.tap(this); forDogs = !forDogs; renderChips() }
        findViewById<View>(R.id.btnSave).setOnClickListener { save() }

        val id = intent.getIntExtra(EXTRA_SERVICE_ID, 0)
        if (id != 0) {
            findViewById<TextView>(R.id.tvTitle).text = getString(R.string.edit_service)
            lifecycleScope.launch {
                vm.getService(id)?.let { fill(it) }
            }
        }
        renderMinutes()
        renderChips()
    }

    private fun fill(s: Service) {
        editing = s
        etName.setText(s.name)
        etPrice.setText(if (s.price % 1.0 == 0.0) s.price.toInt().toString() else s.price.toString())
        etDesc.setText(s.description)
        minutes = s.durationMin
        forCats = s.forCats
        forDogs = s.forDogs
        swActive.isChecked = s.active
        renderMinutes()
        renderChips()
    }

    private fun renderMinutes() {
        tvMinutes.text = "$minutes min"
    }

    private fun renderChips() {
        listOf(chipCats to forCats, chipDogs to forDogs).forEach { (chip, on) ->
            val label = if (chip == chipCats) "Cats" else "Dogs"
            chip.text = if (on) "✓ $label" else "+ $label"
            chip.tint(if (on) R.color.purple else R.color.white)
            chip.textColor(if (on) R.color.white else R.color.body)
        }
    }

    private fun save() {
        val name = etName.text.toString().trim()
        val price = etPrice.text.toString().toDoubleOrNull()
        when {
            name.isEmpty() -> { etName.error = "Please enter a service name"; Sound.error(this); return }
            price == null || price <= 0 -> { etPrice.error = "Enter a valid price"; Sound.error(this); return }
            !forCats && !forDogs -> {
                Toast.makeText(this, "Choose at least Cats or Dogs", Toast.LENGTH_SHORT).show()
                Sound.error(this); return
            }
        }
        val service = Service(
            serviceId = editing?.serviceId ?: 0,
            name = name,
            description = etDesc.text.toString().trim(),
            price = price!!,
            durationMin = minutes,
            forCats = forCats,
            forDogs = forDogs,
            active = swActive.isChecked
        )
        vm.saveService(service) {
            Sound.success(this)
            Toast.makeText(this, "Service saved", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    companion object {
        const val EXTRA_SERVICE_ID = "service_id"
    }
}
