# 🐾 PawCare – Pet Grooming & Clinic Booking System

PawCare is an Android app for booking pet grooming and vet clinic appointments. Pet owners can register their cats and dogs, pick one or more services, choose an available time slot and track their bookings. The clinic admin manages bookings, services, time slots and staff from a separate admin dashboard.

> Project for **BITP 3453 Mobile Application Development** (Semester 1, 2026/2027)

---

## ✨ Features

### Pet Owner
- **Sign up, login & forgot password** (with *Remember me*)
- **Home** – next booking card, quick actions and popular services
- **My Pets** – add, edit and filter pets (cat / dog) with photo, age, weight and gender
- **Live breed info** – breed description, temperament and life span from TheCatAPI / TheDogAPI
- **Book a slot** – choose a pet, **one or more services**, then a date and an open time slot
- **Review & Pay** – add a note for the groomer and choose a payment method
    - Pay at the counter, or **demo** online banking (FPX) / card payment *(no real payment is made)*
- **My Bookings** – upcoming, completed and cancelled bookings, with **cancel** and **reschedule**
- **Notifications** – booking received, approved, completed or cancelled
- **Booking reminder** – a notification 1 hour before each visit
- **Profile & Settings** – edit profile, sound effects, booking reminders and **dark mode**

### Admin
- **Login with username** (`admin`)
- **Dashboard** – today's bookings, pending approvals, completed visits and today's revenue
- **Bookings** – search and filter; approve, reject, reschedule or mark as done; see the owner's note and payment status
- **Services** – add, edit and turn services on or off
- **Slots & Staff** – open or close time slots for each day and set staff on/off duty
- **Daily check** – expired pending bookings are cancelled automatically and the admin is notified of bookings waiting for approval

---

## 🧩 Assignment requirements

| Requirement | How PawCare uses it |
|---|---|
| SharedPreferences | Login session, *Remember me*, sound, booking reminders and dark mode settings (`util/Session.kt`) |
| Activities & Background Task | 20+ activities; **WorkManager** for booking reminders and the admin daily check (`work/`) |
| UI/UX design | Custom design based on our Figma mockup, Nunito font, sounds, animations and dark mode |
| Room + LiveData + ViewModel | Local database with users, pets, services, staff, bookings, time slots and payments (`data/`, `AdminViewModel`) |
| API configuration | TheCatAPI / TheDogAPI breed search over HTTPS on a background thread (`data/BreedApi.kt`) |

---

## 🛠️ Tech stack

- **Language:** Kotlin
- **IDE:** Android Studio
- **Min SDK:** 24 (Android 7.0) · **Target SDK:** 37
- **Libraries:** AndroidX AppCompat, Material 3, RecyclerView, Room, Lifecycle (ViewModel / LiveData), WorkManager

---

## ▶️ How to run

1. Clone this repository and open it in **Android Studio**.
2. Click **Sync Now** to download the Gradle dependencies.
3. Add your own free API keys from [thecatapi.com](https://thecatapi.com) and [thedogapi.com](https://thedogapi.com) in `data/BreedApi.kt` (`CAT_API_KEY` and `DOG_API_KEY`).
4. Run the app on an emulator or Android device (Android 7.0 or newer).

### Test accounts

| Role | Login | Password |
|---|---|---|
| Admin | `admin` (Admin tab) | `admin123` |
| Pet Owner | `aina@email.com` | `aina123` |

---

## 👥 Team

| Member | Name                            | Matric No. | Modules |
|---|---------------------------------|------------|---|
| A | NUR SYAHIRAH BALQIS BINTI RAMLI | B0325***** | Admin module, Room database, Login, background tasks (WorkManager), dark mode, design integration |
| B | NURNISA NABIHAH BINTI KHALID    | B0325***** | Sign Up, Forgot Password, Home, My Pets, Add/Edit Pet, Profile, Edit Profile |
| C | UMMU HAZIQAH BINTI MD ARSAD     | B0325***** | Choose Service, Book a Slot, Review & Pay, My Bookings, Notifications |
