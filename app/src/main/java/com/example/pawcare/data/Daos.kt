package com.example.pawcare.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface UserDao {
    @Query("""
        UPDATE User SET name = :name, email = :email, phone = :phone, address = :address,
            photoUri = :photoUri WHERE userId = :id AND role = 'user'
    """)
    suspend fun updateProfile(id: Int, name: String, email: String, phone: String, address: String, photoUri: String?): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: User): Long

    @Query("SELECT * FROM User WHERE email = :email AND password = :password LIMIT 1")
    suspend fun login(email: String, password: String): User?

    @Query("SELECT * FROM User WHERE userId = :id")
    suspend fun getById(id: Int): User?
}

@Dao
interface PetDao {
    @Query("SELECT * FROM Pet WHERE petId = :petId AND ownerId = :ownerId")
    suspend fun getOwnedPet(petId: Int, ownerId: Int): Pet?

    @Insert
    suspend fun insert(pet: Pet): Long

    @Update
    suspend fun update(pet: Pet)

    @Delete
    suspend fun delete(pet: Pet)

    @Query("SELECT * FROM Pet WHERE ownerId = :ownerId ORDER BY name")
    fun getByOwner(ownerId: Int): LiveData<List<Pet>>
}

@Dao
interface ServiceDao {
    @Query("SELECT * FROM Service ORDER BY active DESC, name")
    fun getAll(): LiveData<List<Service>>

    @Query("SELECT * FROM Service WHERE active = 1 ORDER BY name")
    fun getActive(): LiveData<List<Service>>

    @Query("SELECT COUNT(*) FROM Service WHERE active = 1")
    fun countActive(): LiveData<Int>

    @Query("SELECT * FROM Service WHERE serviceId = :id")
    suspend fun getById(id: Int): Service?

    @Insert
    suspend fun insert(service: Service): Long

    @Update
    suspend fun update(service: Service)

    @Query("UPDATE Service SET active = :active WHERE serviceId = :id")
    suspend fun setActive(id: Int, active: Boolean)
}

@Dao
interface StaffDao {
    @Query("SELECT * FROM Staff ORDER BY staffId")
    fun getAll(): LiveData<List<Staff>>

    @Query("UPDATE Staff SET onDuty = :onDuty WHERE staffId = :id")
    suspend fun setOnDuty(id: Int, onDuty: Boolean)
}

@Dao
interface BookingDao {
    @Insert
    suspend fun insert(booking: Booking): Long

    /** Simpan senarai servis untuk satu booking (multiple choice). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertServices(items: List<BookingService>)

    @Query("UPDATE Booking SET status = :status WHERE bookingId = :id")
    suspend fun updateStatus(id: Int, status: String)

    @Query(
        "SELECT b.bookingId, b.date, b.time, b.status, b.price, b.note, " +
                "IFNULL(bp.method, 'Counter') AS payMethod, IFNULL(bp.paid, 0) AS paid, " +
                "p.name AS petName, u.name AS ownerName, IFNULL((SELECT GROUP_CONCAT(s2.name, ' + ') FROM BookingService bs " +
                "INNER JOIN Service s2 ON s2.serviceId = bs.serviceId WHERE bs.bookingId = b.bookingId), s.name) AS serviceName " +
                "FROM Booking b " +
                "LEFT JOIN BookingPayment bp ON bp.bookingId = b.bookingId " +
                "INNER JOIN Pet p ON p.petId = b.petId " +
                "INNER JOIN User u ON u.userId = b.userId " +
                "INNER JOIN Service s ON s.serviceId = b.serviceId " +
                "ORDER BY b.date, b.time"
    )
    fun getAllDetails(): LiveData<List<BookingDetail>>

    @Query(
        "SELECT b.bookingId, b.date, b.time, b.status, b.price, b.note, " +
                "IFNULL(bp.method, 'Counter') AS payMethod, IFNULL(bp.paid, 0) AS paid, " +
                "p.name AS petName, u.name AS ownerName, IFNULL((SELECT GROUP_CONCAT(s2.name, ' + ') FROM BookingService bs " +
                "INNER JOIN Service s2 ON s2.serviceId = bs.serviceId WHERE bs.bookingId = b.bookingId), s.name) AS serviceName " +
                "FROM Booking b " +
                "LEFT JOIN BookingPayment bp ON bp.bookingId = b.bookingId " +
                "INNER JOIN Pet p ON p.petId = b.petId " +
                "INNER JOIN User u ON u.userId = b.userId " +
                "INNER JOIN Service s ON s.serviceId = b.serviceId " +
                "WHERE b.date = :date AND b.status NOT IN ('Rejected', 'Cancelled') " +
                "ORDER BY b.time"
    )
    fun getDetailsOn(date: String): LiveData<List<BookingDetail>>

    @Query("SELECT COUNT(*) FROM Booking WHERE date = :date AND status NOT IN ('Rejected', 'Cancelled')")
    fun countOn(date: String): LiveData<Int>

    @Query("SELECT COUNT(*) FROM Booking WHERE status = :status")
    fun countByStatus(status: String): LiveData<Int>

    @Query("SELECT COUNT(*) FROM Booking WHERE date = :date AND status = :status")
    fun countStatusOn(date: String, status: String): LiveData<Int>

    @Query("SELECT IFNULL(SUM(price), 0) FROM Booking WHERE date = :date AND status = 'Done'")
    fun revenueOn(date: String): LiveData<Double>

    @Query("SELECT time FROM Booking WHERE date = :date AND status IN ('Pending', 'Confirmed', 'Done')")
    fun bookedTimes(date: String): LiveData<List<String>>
    @Query(
        "SELECT b.bookingId, b.date, b.time, b.status, b.price, b.note, " +
                "IFNULL(bp.method, 'Counter') AS payMethod, IFNULL(bp.paid, 0) AS paid, " +
                "p.name AS petName, u.name AS ownerName, IFNULL((SELECT GROUP_CONCAT(s2.name, ' + ') FROM BookingService bs " +
                "INNER JOIN Service s2 ON s2.serviceId = bs.serviceId WHERE bs.bookingId = b.bookingId), s.name) AS serviceName " +
                "FROM Booking b " +
                "LEFT JOIN BookingPayment bp ON bp.bookingId = b.bookingId " +
                "INNER JOIN Pet p ON p.petId = b.petId " +
                "INNER JOIN User u ON u.userId = b.userId " +
                "INNER JOIN Service s ON s.serviceId = b.serviceId " +
                "WHERE b.userId = :userId " +
                "ORDER BY b.date DESC, b.time"
    )
    fun getByUser(userId: Int): LiveData<List<BookingDetail>>

    // ---- Untuk My Bookings (kad ada jenis & baka haiwan) ----
    @Query(
        "SELECT b.bookingId, b.petId, b.serviceId, b.date, b.time, b.status, b.price, " +
                "IFNULL(bp.method, 'Counter') AS payMethod, IFNULL(bp.paid, 0) AS paid, " +
                "p.name AS petName, p.type AS petType, p.breed AS petBreed, IFNULL((SELECT GROUP_CONCAT(s2.name, ' + ') FROM BookingService bs " +
                "INNER JOIN Service s2 ON s2.serviceId = bs.serviceId WHERE bs.bookingId = b.bookingId), s.name) AS serviceName " +
                "FROM Booking b " +
                "LEFT JOIN BookingPayment bp ON bp.bookingId = b.bookingId " +
                "INNER JOIN Pet p ON p.petId = b.petId " +
                "INNER JOIN Service s ON s.serviceId = b.serviceId " +
                "WHERE b.userId = :userId " +
                "ORDER BY b.date, b.time"
    )
    fun getCardsByUser(userId: Int): LiveData<List<BookingCard>>

    /** Masa yang dah ditempah pada tarikh tu (kecuali booking sendiri) – untuk Reschedule. */
    @Query("SELECT time FROM Booking WHERE date = :date AND bookingId != :exceptId AND status IN ('Pending', 'Confirmed', 'Done')")
    suspend fun takenTimes(date: String, exceptId: Int): List<String>

    /** Tukar tarikh/masa; status kembali Pending supaya admin lulus semula. */
    @Query("UPDATE Booking SET date = :date, time = :time, status = 'Pending' WHERE bookingId = :id")
    suspend fun reschedule(id: Int, date: String, time: String)

    // ---- Untuk background task (WorkManager) ----
    @Query("SELECT * FROM Booking WHERE bookingId = :id")
    suspend fun getBooking(id: Int): Booking?

    /** Booking Pending yang tarikhnya dah lepas → Cancelled. Pulangkan bilangan yang ditukar. */
    @Query("UPDATE Booking SET status = 'Cancelled' WHERE status = 'Pending' AND date < :today")
    suspend fun cancelExpiredPending(today: String): Int

    @Query("SELECT COUNT(*) FROM Booking WHERE status = 'Pending'")
    suspend fun countPendingNow(): Int

    /** Admin tukar tarikh/masa – status kekal (contoh: Confirmed kekal Confirmed). */
    @Query("UPDATE Booking SET date = :date, time = :time WHERE bookingId = :id")
    suspend fun moveBooking(id: Int, date: String, time: String)

    // ---- Cara bayar ----
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePayment(payment: BookingPayment)

    @Query("SELECT * FROM BookingPayment WHERE bookingId = :id")
    suspend fun getPayment(id: Int): BookingPayment?
}

@Dao
interface SlotDao {
    @Query("SELECT time FROM ClosedSlot WHERE date = :date")
    fun closedTimes(date: String): LiveData<List<String>>

    @Query("SELECT time FROM ClosedSlot WHERE date = :date")
    suspend fun closedTimesNow(date: String): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun close(slot: ClosedSlot)

    @Query("DELETE FROM ClosedSlot WHERE date = :date AND time = :time")
    suspend fun open(date: String, time: String)
}
