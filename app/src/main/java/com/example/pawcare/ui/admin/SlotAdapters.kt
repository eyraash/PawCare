package com.example.pawcare.ui.admin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.pawcare.R
import com.example.pawcare.data.Staff
import com.example.pawcare.util.DateUtil
import com.example.pawcare.util.textColor
import com.example.pawcare.util.tint

/** Jalur tarikh 7 hari. */
class DateAdapter(
    private val days: List<String>,
    private val onPick: (String) -> Unit
) : RecyclerView.Adapter<DateAdapter.Holder>() {

    var selected: String = days.first()
        set(value) { field = value; notifyDataSetChanged() }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val day: TextView = view.findViewById(R.id.tvDay)
        val num: TextView = view.findViewById(R.id.tvNum)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_date, parent, false)
    )

    override fun getItemCount() = days.size

    override fun onBindViewHolder(h: Holder, position: Int) {
        val d = days[position]
        val on = d == selected
        h.day.text = DateUtil.dayShort(d)
        h.num.text = DateUtil.dayNumber(d)
        h.itemView.setBackgroundResource(if (on) R.drawable.bg_date_on else R.drawable.bg_date_off)
        h.day.textColor(if (on) R.color.white else R.color.ink)
        h.num.textColor(if (on) R.color.white else R.color.ink)
        h.itemView.setOnClickListener { onPick(d) }
    }
}

/** Grid slot masa: OPEN / CLOSED / BOOKED. */
class SlotAdapter(
    private val onTap: (SlotState) -> Unit
) : RecyclerView.Adapter<SlotAdapter.Holder>() {

    private var items: List<SlotState> = emptyList()

    fun submit(list: List<SlotState>) {
        items = list
        notifyDataSetChanged()
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val time: TextView = view.findViewById(R.id.tvTime)
        val state: TextView = view.findViewById(R.id.tvState)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_slot, parent, false)
    )

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: Holder, position: Int) {
        val s = items[position]
        val (bg, fg, label) = when {
            s.booked -> Triple(R.color.booked_bg, R.color.booked_text, "BOOKED")
            s.closed -> Triple(R.color.slot_closed, R.color.muted, "CLOSED")
            else -> Triple(R.color.purple, R.color.white, "OPEN")
        }
        h.itemView.tint(bg)
        h.time.text = DateUtil.timeLabel(s.time)
        h.state.text = label
        h.time.textColor(fg)
        h.state.textColor(fg)
        h.itemView.setOnClickListener { onTap(s) }
    }
}

/** Kad staff: tekan untuk tukar On duty / Off. */
class StaffAdapter(
    private val onTap: (Staff) -> Unit
) : RecyclerView.Adapter<StaffAdapter.Holder>() {

    private var items: List<Staff> = emptyList()

    fun submit(list: List<Staff>) {
        items = list
        notifyDataSetChanged()
    }

    private val avatarColors = listOf(
        R.color.peach to R.color.peach_text,
        R.color.green_bg to R.color.green,
        R.color.blue_bg to R.color.blue
    )

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val avatar: TextView = view.findViewById(R.id.tvAvatar)
        val name: TextView = view.findViewById(R.id.tvName)
        val duty: TextView = view.findViewById(R.id.tvDuty)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_staff, parent, false)
    )

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: Holder, position: Int) {
        val st = items[position]
        val (bg, fg) = avatarColors[position % avatarColors.size]
        h.avatar.text = st.name.removePrefix("Dr. ").take(1).uppercase()
        h.avatar.tint(bg)
        h.avatar.textColor(fg)
        h.name.text = st.name
        h.duty.text = if (st.onDuty) "On duty" else "Off"
        h.duty.textColor(if (st.onDuty) R.color.purple_text else R.color.muted)
        h.itemView.setBackgroundResource(if (st.onDuty) R.drawable.bg_staff_on else R.drawable.bg_card)
        h.itemView.setOnClickListener { onTap(st) }
    }
}
