package com.example.pawcare.ui.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.example.pawcare.data.AppDatabase
import com.example.pawcare.data.Booking
import com.example.pawcare.data.BookingDetail
import com.example.pawcare.data.ClosedSlot
import com.example.pawcare.data.Service
import com.example.pawcare.data.Staff
import com.example.pawcare.util.DateUtil
import kotlinx.coroutines.launch

/** Satu slot masa dalam skrin Slots & Staff. */
data class SlotState(val time: String, val booked: Boolean, val closed: Boolean)

/**
 * ViewModel untuk semua skrin admin.
 * Data dibaca dari Room sebagai LiveData, jadi skrin auto-update bila database berubah.
 */
class AdminViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    private val bookingDao = db.bookingDao()
    private val serviceDao = db.serviceDao()
    private val staffDao = db.staffDao()
    private val slotDao = db.slotDao()

    val today: String = DateUtil.today()

    // ---------- Dashboard ----------
    val todayCount: LiveData<Int> = bookingDao.countOn(today)
    val pendingCount: LiveData<Int> = bookingDao.countByStatus(Booking.PENDING)
    val doneToday: LiveData<Int> = bookingDao.countStatusOn(today, Booking.DONE)
    val revenueToday: LiveData<Double> = bookingDao.revenueOn(today)
    val todaySchedule: LiveData<List<BookingDetail>> = bookingDao.getDetailsOn(today)

    // ---------- Manage Bookings ----------
    val allBookings: LiveData<List<BookingDetail>> = bookingDao.getAllDetails()

    fun setBookingStatus(bookingId: Int, status: String) {
        viewModelScope.launch { bookingDao.updateStatus(bookingId, status) }
    }

    // ---------- Services ----------
    val services: LiveData<List<Service>> = serviceDao.getAll()
    val activeServiceCount: LiveData<Int> = serviceDao.countActive()

    fun setServiceActive(serviceId: Int, active: Boolean) {
        viewModelScope.launch { serviceDao.setActive(serviceId, active) }
    }

    suspend fun getService(serviceId: Int): Service? = serviceDao.getById(serviceId)

    fun saveService(service: Service, onDone: () -> Unit) {
        viewModelScope.launch {
            if (service.serviceId == 0) serviceDao.insert(service) else serviceDao.update(service)
            onDone()
        }
    }

    // ---------- Slots & Staff ----------
    val days: List<String> = DateUtil.nextDays(7)
    val selectedDate = MutableLiveData(today)

    private val bookedTimes: LiveData<List<String>> = selectedDate.switchMap { bookingDao.bookedTimes(it) }
    private val closedTimes: LiveData<List<String>> = selectedDate.switchMap { slotDao.closedTimes(it) }

    val slots: LiveData<List<SlotState>> = MediatorLiveData<List<SlotState>>().apply {
        val rebuild = {
            val booked = bookedTimes.value.orEmpty()
            val closed = closedTimes.value.orEmpty()
            value = DateUtil.SLOT_TIMES.map { SlotState(it, it in booked, it in closed) }
        }
        addSource(bookedTimes) { rebuild() }
        addSource(closedTimes) { rebuild() }
    }

    fun selectDate(date: String) {
        selectedDate.value = date
    }

    /** Slot yang dah ditempah tak boleh ditutup. */
    fun toggleSlot(slot: SlotState) {
        if (slot.booked) return
        val date = selectedDate.value ?: today
        viewModelScope.launch {
            if (slot.closed) slotDao.open(date, slot.time)
            else slotDao.close(ClosedSlot(date = date, time = slot.time))
        }
    }

    val staff: LiveData<List<Staff>> = staffDao.getAll()

    fun toggleStaff(member: Staff) {
        viewModelScope.launch { staffDao.setOnDuty(member.staffId, !member.onDuty) }
    }
}
