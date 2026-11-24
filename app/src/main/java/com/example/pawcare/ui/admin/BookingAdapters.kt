package com.example.pawcare.ui.admin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.pawcare.R
import com.example.pawcare.data.Booking
import com.example.pawcare.data.BookingDetail
import com.example.pawcare.util.DateUtil
import com.example.pawcare.util.showStatus
import com.google.android.material.button.MaterialButton

private object BookingDiff : DiffUtil.ItemCallback<BookingDetail>() {
    override fun areItemsTheSame(a: BookingDetail, b: BookingDetail) = a.bookingId == b.bookingId
    override fun areContentsTheSame(a: BookingDetail, b: BookingDetail) = a == b
}

/** Senarai "Today's schedule" dalam Dashboard. */
class ScheduleAdapter(
    private val onApprove: (BookingDetail) -> Unit
) : ListAdapter<BookingDetail, ScheduleAdapter.Holder>(BookingDiff) {

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val time: TextView = view.findViewById(R.id.tvTime)
        val ampm: TextView = view.findViewById(R.id.tvAmPm)
        val title: TextView = view.findViewById(R.id.tvTitle)
        val owner: TextView = view.findViewById(R.id.tvOwner)
        val status: TextView = view.findViewById(R.id.tvStatus)
        val approve: MaterialButton = view.findViewById(R.id.btnApprove)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_schedule, parent, false)
    )

    override fun onBindViewHolder(h: Holder, position: Int) {
        val b = getItem(position)
        val label = DateUtil.timeLabel(b.time).split(" ")
        h.time.text = label[0]
        h.ampm.text = label[1]
        h.title.text = "${b.petName} · ${b.serviceName}"
        h.owner.text = "Owner: ${b.ownerName}"
        val pending = b.status == Booking.PENDING
        h.approve.visibility = if (pending) View.VISIBLE else View.GONE
        h.status.visibility = if (pending) View.GONE else View.VISIBLE
        h.status.showStatus(b.status)
        h.approve.setOnClickListener { onApprove(b) }
    }
}

/** Senarai penuh dalam skrin Manage Bookings. */
class BookingAdapter(
    private val onAction: (BookingDetail, String) -> Unit,
    private val onReschedule: (BookingDetail) -> Unit
) : ListAdapter<BookingDetail, BookingAdapter.Holder>(BookingDiff) {

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.tvTitle)
        val subtitle: TextView = view.findViewById(R.id.tvSubtitle)
        val status: TextView = view.findViewById(R.id.tvStatus)
        val actions: View = view.findViewById(R.id.rowActions)
        val left: MaterialButton = view.findViewById(R.id.btnLeft)
        val right: MaterialButton = view.findViewById(R.id.btnRight)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_admin_booking, parent, false)
    )

    override fun onBindViewHolder(h: Holder, position: Int) {
        val b = getItem(position)
        val ctx = h.itemView.context
        h.title.text = "${b.petName} · ${b.serviceName}"
        h.subtitle.text = "${b.ownerName} · ${DateUtil.pretty(b.date)}, ${DateUtil.timeLabel(b.time)}"
        h.status.showStatus(b.status)

        when (b.status) {
            Booking.PENDING -> {
                h.actions.visibility = View.VISIBLE
                h.left.text = ctx.getString(R.string.reject)
                h.left.setTextColor(ctx.getColor(R.color.red))
                h.left.strokeColor = ctx.getColorStateList(R.color.red_border)
                h.left.setOnClickListener { onAction(b, Booking.REJECTED) }
                h.right.text = ctx.getString(R.string.approve)
                h.right.backgroundTintList = ctx.getColorStateList(R.color.purple)
                h.right.setOnClickListener { onAction(b, Booking.CONFIRMED) }
            }
            Booking.CONFIRMED -> {
                h.actions.visibility = View.VISIBLE
                h.left.text = ctx.getString(R.string.reschedule)
                h.left.setTextColor(ctx.getColor(R.color.body))
                h.left.strokeColor = ctx.getColorStateList(R.color.lavender_border)
                h.left.setOnClickListener { onReschedule(b) }
                h.right.text = ctx.getString(R.string.mark_done)
                h.right.backgroundTintList = ctx.getColorStateList(R.color.green)
                h.right.setOnClickListener { onAction(b, Booking.DONE) }
            }
            else -> h.actions.visibility = View.GONE
        }
    }
}
