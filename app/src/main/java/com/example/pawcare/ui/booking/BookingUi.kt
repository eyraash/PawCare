package com.example.pawcare.ui.booking

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat

// Warna ikut design leader
internal val PURPLE = Color.parseColor("#6750A4")
internal val PURPLE_TEXT = Color.parseColor("#5B47A8")
internal val PURPLE_LIGHT = Color.parseColor("#F1ECFA")
internal val SELECTED_BG = Color.parseColor("#F7F4FD")
internal val BORDER = Color.parseColor("#E4DDF3")
internal val CARD_BORDER = Color.parseColor("#ECE6F7")
internal val RING = Color.parseColor("#A79BC8")
internal val PROGRESS_OFF = Color.parseColor("#DCD2F2")
internal val TEXT_DARK = Color.parseColor("#2E2560")
internal val TEXT_GREY = Color.parseColor("#5E5873")
internal val DISABLED_BG = Color.parseColor("#E7E3EE")
internal val DISABLED_TEXT = Color.parseColor("#6B6580")
internal val PAGE_BG = Color.parseColor("#FBFAFF")

internal fun Context.pxOf(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()

/** Bentuk bulat/kad dengan warna isi dan border. strokeDp boleh 1.5f. */
internal fun Context.shape(
    fill: Int,
    stroke: Int = Color.TRANSPARENT,
    strokeDp: Number = 0,
    radiusDp: Int = 12,
    oval: Boolean = false
): GradientDrawable = GradientDrawable().apply {
    shape = if (oval) GradientDrawable.OVAL else GradientDrawable.RECTANGLE
    setColor(fill)
    cornerRadius = pxOf(radiusDp).toFloat()
    val w = strokeDp.toFloat()
    if (w > 0f) setStroke(Math.max(1, Math.round(w * resources.displayMetrics.density)), stroke)
}

/** Cari gambar pet: res/drawable/pet_cat dan pet_dog. Kalau tiada, return 0 (guna emoji). */
internal fun Context.petImageRes(type: String): Int =
    resources.getIdentifier(if (type == "Cat") "pet_cat" else "pet_dog", "drawable", packageName)

private fun Context.nunitoFont(name: String): Typeface? {
    val id = resources.getIdentifier(name, "font", packageName)
    return if (id != 0) ResourcesCompat.getFont(this, id) else null
}

/**
 * Pasang font Nunito pada semua TextView di bawah view ini (tebal = Black, biasa = SemiBold).
 * Kalau fail font belum ada dalam res/font, tiada apa berlaku.
 * Panggil sekali sahaja pada view yang baru dibina.
 */
internal fun View.applyNunito() {
    val black = context.nunitoFont("nunito_black") ?: return
    val regular = context.nunitoFont("nunito_semibold") ?: return
    fun walk(v: View) {
        if (v is TextView) v.typeface = if (v.typeface?.isBold == true) black else regular
        if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
    }
    walk(this)
}