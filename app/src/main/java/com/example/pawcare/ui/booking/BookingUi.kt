package com.example.pawcare.ui.booking

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable

internal val PURPLE = Color.parseColor("#6B4FA0")
internal val PURPLE_LIGHT = Color.parseColor("#EFE9FB")
internal val BORDER = Color.parseColor("#E3DCF3")
internal val TEXT_DARK = Color.parseColor("#1F1B2E")
internal val TEXT_GREY = Color.parseColor("#8A859B")
internal val DISABLED_BG = Color.parseColor("#EEEBF5")

internal fun Context.pxOf(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()

/** Bentuk bulat/kad dengan warna isi dan border. */
internal fun Context.shape(
    fill: Int,
    stroke: Int = Color.TRANSPARENT,
    strokeDp: Int = 0,
    radiusDp: Int = 12,
    oval: Boolean = false
): GradientDrawable = GradientDrawable().apply {
    shape = if (oval) GradientDrawable.OVAL else GradientDrawable.RECTANGLE
    setColor(fill)
    cornerRadius = pxOf(radiusDp).toFloat()
    if (strokeDp > 0) setStroke(pxOf(strokeDp), stroke)
}