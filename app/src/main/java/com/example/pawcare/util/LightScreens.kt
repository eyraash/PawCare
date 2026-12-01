package com.example.pawcare.util

import android.app.Activity
import android.app.Application
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.WindowCompat
import com.example.pawcare.ui.auth.ForgotActivity
import com.example.pawcare.ui.auth.LoginActivity
import com.example.pawcare.ui.auth.SignUpActivity
import com.example.pawcare.ui.auth.WelcomeActivity

/**
 * Skrin yang SENTIASA tema cerah: Welcome (splash), Login, Sign Up, Forgot Password
 * dan semua skrin admin. Dark mode hanya untuk skrin user.
 *
 * Dipasang sekali (dari WelcomeActivity / LoginActivity) dan berjalan untuk setiap skrin:
 *  - set tema cerah sebelum skrin dibuat
 *  - matikan "Force Dark" Android (kalau tidak, warna cerah tetap digelapkan)
 *  - ikon status bar & nav bar warna gelap supaya nampak atas latar cerah
 */
object LightScreens : Application.ActivityLifecycleCallbacks {

    private var installed = false

    fun install(app: Application) {
        if (installed) return
        installed = true
        app.registerActivityLifecycleCallbacks(this)
    }

    /** Skrin mana yang mesti cerah. */
    fun isLightScreen(activity: Activity): Boolean =
        activity is WelcomeActivity || activity is LoginActivity ||
                activity is SignUpActivity || activity is ForgotActivity ||
                activity.javaClass.name.contains(".ui.admin.")

    /** Paksa tetingkap skrin ini kekal cerah. Panggil selepas setContentView. */
    fun applyLightWindow(activity: Activity) {
        val window = activity.window
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.decorView.isForceDarkAllowed = false
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true      // ikon gelap
            isAppearanceLightNavigationBars = true
        }
    }

    // Sebelum onCreate (Android 10+): set tema cerah untuk skrin ini sahaja
    override fun onActivityPreCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (isLightScreen(activity) && activity is AppCompatActivity) {
            activity.delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO
        }
    }

    // Selepas onCreate (layout dah ada): matikan Force Dark
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (isLightScreen(activity)) applyLightWindow(activity)
    }

    override fun onActivityStarted(activity: Activity) {}
    override fun onActivityResumed(activity: Activity) {}
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}
}
