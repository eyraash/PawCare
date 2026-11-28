package com.example.pawcare.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [User::class, Pet::class, Service::class, Staff::class, Booking::class, ClosedSlot::class, BookingService::class, BookingPayment::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun petDao(): PetDao
    abstract fun serviceDao(): ServiceDao
    abstract fun staffDao(): StaffDao
    abstract fun bookingDao(): BookingDao
    abstract fun slotDao(): SlotDao

    companion object {
        private val ownerProfileMigration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE User ADD COLUMN address TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE User ADD COLUMN photoUri TEXT")
                db.execSQL("ALTER TABLE Pet ADD COLUMN photoUri TEXT")
            }
        }

        /** v3: tambah jadual BookingService (satu booking, banyak servis). Data lama kekal. */
        private val bookingServiceMigration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `BookingService` (`bookingId` INTEGER NOT NULL, " +
                            "`serviceId` INTEGER NOT NULL, PRIMARY KEY(`bookingId`, `serviceId`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_BookingService_serviceId` ON `BookingService` (`serviceId`)")
            }
        }

        /** v4: tambah jadual BookingPayment (cara bayar). Data lama kekal. */
        private val bookingPaymentMigration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `BookingPayment` (`bookingId` INTEGER NOT NULL, " +
                            "`method` TEXT NOT NULL, `paid` INTEGER NOT NULL, PRIMARY KEY(`bookingId`))"
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pawcare.db"
                )
                    .addCallback(SeedCallback)
                    .addMigrations(ownerProfileMigration, bookingServiceMigration, bookingPaymentMigration)
                    // Kalau ubah Entity: naikkan "version" di atas. Data lama dipadam & contoh dimasukkan semula.
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
    }

    /** Masukkan data contoh kali pertama database dicipta (termasuk akaun admin). */
    private object SeedCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            SEED.forEach { db.execSQL(it) }
        }
    }
}

private val SEED = listOf(
    // ---- User (1 = admin) ----
    "INSERT INTO User (name, email, password, phone, role) VALUES ('Admin', 'admin@pawcare.com', 'admin123', '', 'admin')",
    "INSERT INTO User (name, email, password, phone, role) VALUES ('Aina Sofea', 'aina@email.com', 'aina123', '012-3456789', 'user')",
    "INSERT INTO User (name, email, password, phone, role) VALUES ('Imran Hakim', 'imran@email.com', 'imran123', '013-2223344', 'user')",
    "INSERT INTO User (name, email, password, phone, role) VALUES ('Hafiz Rahman', 'hafiz@email.com', 'hafiz123', '017-5556677', 'user')",
    "INSERT INTO User (name, email, password, phone, role) VALUES ('Mei Ling', 'meiling@email.com', 'mei123', '016-8889900', 'user')",

    // ---- Pet ----
    "INSERT INTO Pet (ownerId, name, type, breed, age, weightKg, gender) VALUES (2, 'Luna', 'Cat', 'Persian', 2, 4.2, 'Female')",
    "INSERT INTO Pet (ownerId, name, type, breed, age, weightKg, gender) VALUES (3, 'Max', 'Dog', 'Golden Retriever', 3, 28.0, 'Male')",
    "INSERT INTO Pet (ownerId, name, type, breed, age, weightKg, gender) VALUES (4, 'Milo', 'Cat', 'British Shorthair', 4, 5.1, 'Male')",
    "INSERT INTO Pet (ownerId, name, type, breed, age, weightKg, gender) VALUES (5, 'Coco', 'Dog', 'Poodle', 2, 6.0, 'Female')",
    "INSERT INTO Pet (ownerId, name, type, breed, age, weightKg, gender) VALUES (2, 'Max', 'Dog', 'Golden Retriever', 3, 28.0, 'Male')",

    // ---- Service ----
    "INSERT INTO Service (name, description, price, durationMin, forCats, forDogs, active) VALUES ('Full Grooming', 'Bath, trim & nails', 50, 90, 1, 1, 1)",
    "INSERT INTO Service (name, description, price, durationMin, forCats, forDogs, active) VALUES ('Vet Checkup', 'Health check', 35, 30, 1, 1, 1)",
    "INSERT INTO Service (name, description, price, durationMin, forCats, forDogs, active) VALUES ('Bath & Dry', 'Shampoo & blow dry', 30, 45, 1, 1, 1)",
    "INSERT INTO Service (name, description, price, durationMin, forCats, forDogs, active) VALUES ('Vaccination', 'Yearly shots', 60, 20, 1, 1, 1)",
    // ---- Staff ----
    "INSERT INTO Staff (name, onDuty) VALUES ('Dr. Aisyah', 1)",
    "INSERT INTO Staff (name, onDuty) VALUES ('Faris', 1)",
    "INSERT INTO Staff (name, onDuty) VALUES ('Nurul', 0)",

    // ---- Booking (tarikh ikut hari app pertama kali dibuka) ----
    "INSERT INTO Booking (userId, petId, serviceId, staffId, date, time, price, status, note) VALUES (4, 3, 3, 2, date('now','localtime'), '09:00', 30, 'Done', '')",
    "INSERT INTO Booking (userId, petId, serviceId, staffId, date, time, price, status, note) VALUES (2, 1, 1, 1, date('now','localtime'), '10:00', 50, 'Pending', 'Luna gets nervous around dryers')",
    "INSERT INTO Booking (userId, petId, serviceId, staffId, date, time, price, status, note) VALUES (3, 2, 2, 1, date('now','localtime'), '11:00', 35, 'Pending', '')",
    "INSERT INTO Booking (userId, petId, serviceId, staffId, date, time, price, status, note) VALUES (5, 4, 4, NULL, date('now','localtime','+1 day'), '14:00', 60, 'Confirmed', '')",
    "INSERT INTO Booking (userId, petId, serviceId, staffId, date, time, price, status, note) VALUES (2, 1, 3, 2, date('now','localtime','-3 day'), '15:00', 30, 'Done', '')",

    // ---- Slot ditutup ----
    "INSERT INTO ClosedSlot (date, time) VALUES (date('now','localtime'), '18:00')"
)
