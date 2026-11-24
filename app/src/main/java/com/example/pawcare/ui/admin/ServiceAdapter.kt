package com.example.pawcare.ui.admin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pawcare.R
import com.example.pawcare.data.Service
import com.example.pawcare.util.DateUtil
import com.example.pawcare.util.tint
import com.google.android.material.materialswitch.MaterialSwitch

class ServiceAdapter(
    private val onEdit: (Service) -> Unit,
    private val onToggle: (Service, Boolean) -> Unit
) : ListAdapter<Service, ServiceAdapter.Holder>(Diff) {

    private object Diff : DiffUtil.ItemCallback<Service>() {
        override fun areItemsTheSame(a: Service, b: Service) = a.serviceId == b.serviceId
        override fun areContentsTheSame(a: Service, b: Service) = a == b
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val iconBox: View = view.findViewById(R.id.iconBox)
        val icon: ImageView = view.findViewById(R.id.ivIcon)
        val name: TextView = view.findViewById(R.id.tvName)
        val meta: TextView = view.findViewById(R.id.tvMeta)
        val edit: ImageButton = view.findViewById(R.id.btnEdit)
        val toggle: MaterialSwitch = view.findViewById(R.id.swActive)
    }

    /** Warna kotak ikon bergilir-gilir supaya senarai nampak ceria. */
    private val palette = listOf(
        R.color.lavender to R.color.purple_text,
        R.color.blue_bg to R.color.blue,
        R.color.teal_bg to R.color.teal,
        R.color.orange_bg to R.color.orange
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_admin_service, parent, false)
    )

    override fun onBindViewHolder(h: Holder, position: Int) {
        val s = getItem(position)
        val (bg, fg) = palette[position % palette.size]
        h.iconBox.tint(bg)
        h.icon.setColorFilter(h.itemView.context.getColor(fg))
        h.name.text = s.name
        h.meta.text = "${DateUtil.money(s.price)} · ${s.durationMin} min"
        h.itemView.alpha = if (s.active) 1f else 0.6f

        h.toggle.setOnCheckedChangeListener(null)   // elak trigger semasa recycle
        h.toggle.isChecked = s.active
        h.toggle.setOnCheckedChangeListener { _, checked -> onToggle(s, checked) }
        h.edit.setOnClickListener { onEdit(s) }
    }
}
