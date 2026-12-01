package com.example.pawcare.ui.auth

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.pawcare.R
import kotlin.random.Random

class WelcomeActivity : AppCompatActivity() {

    private lateinit var bubbleLayer: FrameLayout
    private lateinit var tvCaption: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        // Skrin ini sentiasa tema cerah (tak ikut dark mode sistem / user)
        delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_welcome)

        bubbleLayer = findViewById(R.id.bubbleLayer)
        tvCaption = findViewById(R.id.tvCaption)

        findViewById<View>(R.id.btnGetStarted).setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }

        // Butang + garis luar zoom in zoom out sekali
        ObjectAnimator.ofPropertyValuesHolder(
            findViewById<View>(R.id.btnBox),
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.05f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.05f)
        ).apply {
            duration = 900
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }

        bubbleLayer.post { repeat(7) { createBubble() } }
    }

    private fun createBubble() {
        val size = (Random.nextInt(40, 90) * resources.displayMetrics.density).toInt()
        val bubble = View(this).apply {
            layoutParams = FrameLayout.LayoutParams(size, size)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#55C9B8F0"))
                setStroke(2, Color.parseColor("#88FFFFFF"))
            }
            x = Random.nextInt(0, (bubbleLayer.width - size).coerceAtLeast(1)).toFloat()
            y = 0f
        }
        bubbleLayer.addView(bubble)

        val floatUp = ObjectAnimator.ofFloat(
            bubble, "translationY",
            bubbleLayer.height.toFloat(), -size.toFloat()
        ).apply {
            duration = Random.nextLong(7000, 14000)
            interpolator = LinearInterpolator()
            repeatCount = ValueAnimator.INFINITE
            startDelay = Random.nextLong(0, 4000)
            start()
        }

        bubble.setOnClickListener {
            floatUp.cancel()
            bubble.animate().scaleX(1.6f).scaleY(1.6f).alpha(0f).setDuration(200)
                .withEndAction {
                    bubbleLayer.removeView(bubble)
                    showWakeMessage()
                    createBubble()
                }.start()
        }
    }

    private fun showWakeMessage() {
        tvCaption.text = "Oops! You woke up the cat & dog 🐱🐶"
        tvCaption.removeCallbacks(resetCaption)
        tvCaption.postDelayed(resetCaption, 2500)
    }

    private val resetCaption = Runnable {
        tvCaption.text = "shhh... the cat & dog are sleeping"
    }
}