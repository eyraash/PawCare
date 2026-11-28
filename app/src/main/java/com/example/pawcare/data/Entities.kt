package com.example.pawcare.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Jadual User – pemilik haiwan dan admin. Kolum role menentukan jenis akaun. */
@Entity(indices = [Index(value = ["email"], unique = true)])
data class User(
    @PrimaryKey(autoGenerate = true) val userId: Int = 0,
    val name: String,
    val email: String,
    val password: String,
    val phone: String = "",
    val role: String = ROLE_USER,
    @androidx.room.ColumnInfo(defaultValue = "''") val address: String = "",
    val photoUri: String? = null
) {
    companion object {
        const val ROLE_USER = "user"
        const val ROLE_ADMIN = "admin"
    }
}

/** Jadual Pet – setiap haiwan milik seorang User. */
@Entity(
    foreignKeys = [ForeignKey(
        entity = User::class,
        parentColumns = ["userId"],
        childColumns = ["ownerId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("ownerId")]
)
data class Pet(
    @PrimaryKey(autoGenerate = true) val petId: Int = 0,
    val ownerId: Int,
    val name: String,
    val type: String,        // "Cat" atau "Dog"
    val breed: String,
    val age: Int,
    val weightKg: Double,
    val gender: String,
    val photoUri: String? = null
)

/** Jadual Service – servis yang admin tawarkan (grooming, vet, dll). */
@Entity
data class Service(
    @PrimaryKey(autoGenerate = true) val serviceId: Int = 0,
    val name: String,
    val description: String = "",
    val price: Double,
    val durationMin: Int,
    val forCats: Boolean = true,
    val forDogs: Boolean = true,
    val active: Boolean = true   // false = disorok daripada pet owner
)

/** Jadual Staff – groomer / doktor haiwan. */
@Entity
data class Staff(
    @PrimaryKey(autoGenerate = true) val staffId: Int = 0,
    val name: String,
    val onDuty: Boolean = true
)

/** Jadual Booking – tempahan pet owner. date = "yyyy-MM-dd", time = "HH:mm" (24 jam). */
@Entity(
    foreignKeys = [
        ForeignKey(entity = User::class, parentColumns = ["userId"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Pet::class, parentColumns = ["petId"], childColumns = ["petId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Service::class, parentColumns = ["serviceId"], childColumns = ["serviceId"])
    ],
    indices = [Index("userId"), Index("petId"), Index("serviceId"), Index("date")]
)
data class Booking(
    @PrimaryKey(autoGenerate = true) val bookingId: Int = 0,
    val userId: Int,
    val petId: Int,
    val serviceId: Int,
    val staffId: Int? = null,
    val date: String,
    val time: String,
    val price: Double,
    val status: String = PENDING,
    val note: String = ""
) {
    companion object {
        const val PENDING = "Pending"
        const val CONFIRMED = "Confirmed"
        const val DONE = "Done"
        const val REJECTED = "Rejected"
        const val CANCELLED = "Cancelled"
    }
}

/** Jadual ClosedSlot – slot masa yang admin tutup pada tarikh tertentu. */
@Entity(indices = [Index(value = ["date", "time"], unique = true)])
data class ClosedSlot(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val time: String
)

/** Hasil JOIN untuk paparan senarai tempahan (bukan jadual). */
data class BookingDetail(
    val bookingId: Int,
    val date: String,
    val time: String,
    val status: String,
    val price: Double,
    val petName: String,
    val ownerName: String,
    val serviceName: String,
    val note: String,         // nota dari user (boleh kosong)
    val payMethod: String,    // Counter / FPX / Card
    val paid: Boolean
)

/** Hasil JOIN untuk kad My Bookings – ada jenis & baka haiwan (bukan jadual). */
data class BookingCard(
    val bookingId: Int,
    val petId: Int,
    val serviceId: Int,
    val date: String,
    val time: String,
    val status: String,
    val price: Double,
    val petName: String,
    val petType: String,
    val petBreed: String,
    val serviceName: String,
    val payMethod: String,
    val paid: Boolean
)

/**
 * Jadual BookingService – satu booking boleh ada BANYAK servis.
 * (Booking.serviceId masih simpan servis pertama supaya kod lama tak rosak.)
 */
@Entity(primaryKeys = ["bookingId", "serviceId"], indices = [Index("serviceId")])
data class BookingService(
    val bookingId: Int,
    val serviceId: Int
)

/**
 * Jadual BookingPayment – cara bayar untuk setiap booking.
 * method: "Counter" (bayar di kaunter), "FPX" atau "Card" (bayaran DEMO dalam app).
 * Booking tanpa rekod di sini dianggap "Counter" & belum bayar.
 */
@Entity
data class BookingPayment(
    @PrimaryKey val bookingId: Int,
    val method: String,
    val paid: Boolean
) {
    companion object {
        const val COUNTER = "Counter"
        const val FPX = "FPX"
        const val CARD = "Card"
    }
}
