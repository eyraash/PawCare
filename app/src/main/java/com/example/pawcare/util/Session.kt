package com.example.pawcare.util

import android.content.Context
import com.example.pawcare.data.User

/** Simpan status login & tetapan guna SharedPreferences. */
class Session(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("pawcare_prefs", Context.MODE_PRIVATE)

    val userId: Int get() = prefs.getInt(KEY_USER_ID, -1)
    val role: String? get() = prefs.getString(KEY_ROLE, null)
    val name: String get() = prefs.getString(KEY_NAME, "") ?: ""
    private val remember: Boolean get() = prefs.getBoolean(KEY_REMEMBER, false)

    /** Auto-login hanya kalau pengguna tick "Remember me". */
    val isLoggedIn: Boolean get() = userId != -1 && remember

    var lastEmail: String
        get() = prefs.getString(KEY_LAST_EMAIL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_EMAIL, value).apply()

    var soundOn: Boolean
        get() = prefs.getBoolean(KEY_SOUND, true)
        set(value) = prefs.edit().putBoolean(KEY_SOUND, value).apply()

    var bookingReminders: Boolean
        get() = prefs.getBoolean("booking_reminders_$userId", true)
        set(value) = prefs.edit().putBoolean("booking_reminders_$userId", value).apply()

    var darkModeRequested: Boolean
        get() = prefs.getBoolean("dark_mode_$userId", false)
        set(value) = prefs.edit().putBoolean("dark_mode_$userId", value).apply()

    fun refreshProfile(name: String, email: String) {
        prefs.edit()
            .putString(KEY_NAME, name)
            .putString(KEY_LAST_EMAIL, if (remember) email else "")
            .apply()
    }

    fun login(user: User, rememberMe: Boolean) {
        prefs.edit()
            .putInt(KEY_USER_ID, user.userId)
            .putString(KEY_ROLE, user.role)
            .putString(KEY_NAME, user.name)
            .putBoolean(KEY_REMEMBER, rememberMe)
            .putString(KEY_LAST_EMAIL, if (rememberMe) user.email else "")
            .apply()
    }

    fun logout() {
        prefs.edit()
            .remove(KEY_USER_ID)
            .remove(KEY_ROLE)
            .remove(KEY_NAME)
            .remove(KEY_REMEMBER)
            .apply()
    }

    companion object {
        private const val KEY_USER_ID = "user_id"
        private const val KEY_ROLE = "role"
        private const val KEY_NAME = "name"
        private const val KEY_REMEMBER = "remember_me"
        private const val KEY_LAST_EMAIL = "last_email"
        private const val KEY_SOUND = "sound_on"
    }
}
