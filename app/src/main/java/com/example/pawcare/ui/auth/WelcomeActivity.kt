package com.example.pawcare.ui.auth

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.Keyframe
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.pawcare.R
import com.example.pawcare.util.LightScreens
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Welcome / Splash – sebijik macam mockup (Welcome.dc.html):
 *  - latar #EEE8FA + 2 bulatan hiasan
 *  - logo dalam kotak putih yang terapung naik-turun
 *  - 10 bubble naik dari bawah; tekan = "pop" + bunyi
 *  - kucing & anjing tidur (huruf Zz), bila bubble pecah mereka TERJAGA & melompat
 *  - butang Get Started bernafas, gelang mengembang, anak panah bergerak, melantun bila tekan
 * Skrin ini SENTIASA tema cerah.
 */
class WelcomeActivity : AppCompatActivity() {

    private lateinit var bubbleLayer: FrameLayout
    private lateinit var tvCaption: TextView
    private lateinit var ivPets: ImageView
    private lateinit var zz: List<View>
    private val zzAnims = mutableListOf<Animator>()
    private val loopAnims = mutableListOf<Animator>()
    private var awake = false
    private val audio = Executors.newSingleThreadExecutor()

    /** Bubble ikut mockup: [left, saiz, tempoh (saat), delay (saat)] untuk skrin 390 lebar. */
    private val bubbleSpec = listOf(
        floatArrayOf(18f, 64f, 9f, -1f), floatArrayOf(92f, 46f, 7f, -4f),
        floatArrayOf(150f, 80f, 11f, -7f), floatArrayOf(238f, 52f, 8f, -2f),
        floatArrayOf(300f, 70f, 10f, -5f), floatArrayOf(40f, 50f, 8f, -6f),
        floatArrayOf(200f, 44f, 6f, -3f), floatArrayOf(318f, 48f, 7f, -8f),
        floatArrayOf(120f, 58f, 9f, -9f), floatArrayOf(260f, 88f, 12f, -10f)
    )

    private fun dp(v: Float) = v * resources.displayMetrics.density

    override fun onCreate(savedInstanceState: Bundle?) {
        // Skrin ini sentiasa tema cerah (tak ikut dark mode sistem / user)
        delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO
        super.onCreate(savedInstanceState)
        // Pasang penjaga "skrin cerah" untuk Login, Sign Up, Forgot & admin
        LightScreens.install(application)

        setContentView(R.layout.activity_welcome)
        LightScreens.applyLightWindow(this)
        window.statusBarColor = Color.parseColor("#EEE8FA")
        window.navigationBarColor = Color.parseColor("#EEE8FA")

        bubbleLayer = findViewById(R.id.bubbleLayer)
        tvCaption = findViewById(R.id.tvCaption)
        ivPets = findViewById(R.id.ivPets)
        zz = listOf(R.id.zz1, R.id.zz2, R.id.zz3, R.id.zz4).map { findViewById(it) }

        // Bayang ungu lembut (macam box-shadow mockup)
        val logoBox = findViewById<View>(R.id.logoBox)
        val btn = findViewById<View>(R.id.btnGetStarted)
        if (Build.VERSION.SDK_INT >= 28) {
            val purple = Color.parseColor("#6750A4")
            logoBox.outlineSpotShadowColor = purple; logoBox.outlineAmbientShadowColor = purple
            btn.outlineSpotShadowColor = purple; btn.outlineAmbientShadowColor = purple
        }

        // Logo terapung naik-turun (bob 3.2s)
        loopAnims += ObjectAnimator.ofFloat(logoBox, View.TRANSLATION_Y, 0f, -dp(10f)).apply {
            duration = 1600
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }

        startZz()
        setupButton()
        bubbleLayer.post { bubbleSpec.forEach { createBubble(it) } }
    }

    // ---------------- Huruf Zz ----------------

    private fun startZz() {
        zzAnims.forEach { it.cancel() }
        zzAnims.clear()
        val delays = listOf(0L, 800L, 400L, 1300L)
        zz.forEachIndexed { i, v ->
            v.visibility = View.VISIBLE
            v.alpha = 0f
            zzAnims += ObjectAnimator.ofPropertyValuesHolder(
                v,
                PropertyValuesHolder.ofFloat(View.TRANSLATION_X, 0f, dp(16f)),
                PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, 0f, -dp(34f)),
                PropertyValuesHolder.ofFloat(View.SCALE_X, 0.7f, 1.1f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.7f, 1.1f),
                PropertyValuesHolder.ofKeyframe(
                    View.ALPHA,
                    Keyframe.ofFloat(0f, 0f), Keyframe.ofFloat(0.3f, 1f), Keyframe.ofFloat(1f, 0f)
                )
            ).apply {
                duration = 2400
                startDelay = delays[i]
                repeatCount = ValueAnimator.INFINITE
                interpolator = LinearInterpolator()
                start()
            }
        }
    }

    private fun stopZz() {
        zzAnims.forEach { it.cancel() }
        zzAnims.clear()
        zz.forEach { it.visibility = View.INVISIBLE }
    }

    // ---------------- Bangun / tidur ----------------

    private val goBackToSleep = Runnable {
        awake = false
        ivPets.setImageResource(R.drawable.pets_sleeping)
        ivPets.contentDescription = "A puppy and a kitten napping on a cloud"
        tvCaption.text = "shhh… the cat & dog are sleeping"
        tvCaption.setTextColor(Color.parseColor("#5E5873"))
        startZz()
    }

    /** Bubble pecah → kucing & anjing terkejut bangun dan melompat. */
    private fun wakeUp() {
        ivPets.removeCallbacks(goBackToSleep)
        if (!awake) {
            awake = true
            stopZz()
            ivPets.setImageResource(R.drawable.pets_awake)
            ivPets.contentDescription = "The puppy and kitten wake up, startled"
            tvCaption.text = "Oops! You woke them up!"
            tvCaption.setTextColor(Color.parseColor("#B42318"))
        }
        // Lompatan "terkejut" (jolt 0.75s)
        ObjectAnimator.ofPropertyValuesHolder(
            ivPets,
            PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, 0f, -dp(24f), 0f, -dp(9f), 0f),
            PropertyValuesHolder.ofFloat(View.ROTATION, 0f, -2f, 0f, 1f, 0f)
        ).apply {
            duration = 750
            interpolator = DecelerateInterpolator()
            start()
        }
        // Tidur semula selepas 2.6 saat
        ivPets.postDelayed(goBackToSleep, 2600)
    }

    // ---------------- Bubble ----------------

    private fun bubbleDrawable(size: Int): LayerDrawable {
        // Gradien jejari: putih berkilat (32% 30%) → lavender → ungu lutsinar di tepi
        val fill = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            gradientType = GradientDrawable.RADIAL_GRADIENT
            gradientRadius = size * 0.85f
            setGradientCenter(0.32f, 0.30f)
            colors = intArrayOf(
                Color.parseColor("#F2FFFFFF"),
                Color.parseColor("#F2FFFFFF"),
                Color.parseColor("#8CDCD0F6"),
                Color.parseColor("#61967EDE"),
                Color.parseColor("#61967EDE")
            )
        }
        // Garis putih nipis di dalam (inset 1.5px)
        val rim = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.TRANSPARENT)
            setStroke(dp(1.5f).toInt().coerceAtLeast(2), Color.parseColor("#BFFFFFFF"))
        }
        return LayerDrawable(arrayOf<Drawable>(fill, rim))
    }

    private fun createBubble(spec: FloatArray) {
        if (isFinishing) return
        val scale = bubbleLayer.width / dp(390f)           // skala ikut lebar skrin
        val size = (dp(spec[1]) * scale.coerceAtLeast(0.8f)).toInt()
        val bubble = View(this).apply {
            layoutParams = FrameLayout.LayoutParams(size, size).apply {
                leftMargin = (dp(spec[0]) * scale).toInt()
                topMargin = (bubbleLayer.height + dp(90f) - size).toInt()   // mula di bawah skrin (bottom: -90)
            }
            background = bubbleDrawable(size)
            isClickable = true
            contentDescription = "Bubble"
        }
        bubbleLayer.addView(bubble)

        val travel = bubbleLayer.height + dp(90f) + size   // naik sampai hilang di atas
        val rise = ObjectAnimator.ofPropertyValuesHolder(
            bubble,
            PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, 0f, -travel),
            PropertyValuesHolder.ofFloat(View.SCALE_X, 0.7f, 1.05f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 0.7f, 1.05f),
            PropertyValuesHolder.ofKeyframe(
                View.ALPHA,
                Keyframe.ofFloat(0f, 0f), Keyframe.ofFloat(0.08f, 1f), Keyframe.ofFloat(1f, 0f)
            )
        ).apply {
            duration = (spec[2] * 1000).toLong()
            interpolator = LinearInterpolator()
            repeatCount = ValueAnimator.INFINITE
            start()
            // delay negatif (mockup) = mula di tengah perjalanan
            currentPlayTime = ((-spec[3]) * 1000).toLong() % duration
        }
        loopAnims += rise

        bubble.setOnClickListener {
            bubble.isClickable = false
            rise.pause()
            playTone(Random.nextInt(520, 1020).toDouble(), null, 90)   // bunyi "pop"
            if (!awake) {                                              // bunyi "terkejut"
                playTone(500.0, 1100.0, 220)
                bubble.postDelayed({ playTone(700.0, 1300.0, 220) }, 120)
            }
            bubble.animate().scaleX(bubble.scaleX * 1.5f).scaleY(bubble.scaleY * 1.5f)
                .alpha(0f).setDuration(220).start()
            wakeUp()
            // Bubble muncul semula selepas 1.4 saat, dari bawah
            bubble.postDelayed({
                if (isFinishing) return@postDelayed
                bubble.animate().cancel()
                rise.currentPlayTime = 0
                rise.resume()
                bubble.isClickable = true
            }, 1400)
        }
    }

    // ---------------- Bunyi (macam Web Audio dalam mockup) ----------------

    /** Main nada sinus pendek. Jika [to] ada, nada meluncur dari [from] ke [to]. */
    private fun playTone(from: Double, to: Double?, ms: Int) {
        audio.execute {
            try {
                val rate = 22050
                val n = rate * ms / 1000
                val pcm = ShortArray(n)
                var phase = 0.0
                for (i in 0 until n) {
                    val t = i.toDouble() / n
                    val f = if (to == null) from else from + (to - from) * t
                    phase += 2 * PI * f / rate
                    val attack = min(1.0, i / (rate * 0.005))          // naik 5ms
                    val env = attack * exp(-4.0 * t)                   // pudar
                    pcm[i] = (sin(phase) * env * 0.35 * Short.MAX_VALUE).toInt().toShort()
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(rate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(n * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, n)
                track.play()
                Thread.sleep(ms + 60L)
                track.release()
            } catch (e: Exception) { /* tiada bunyi pun tak apa */ }
        }
    }

    // ---------------- Butang Get Started ----------------

    private fun setupButton() {
        val btn = findViewById<View>(R.id.btnGetStarted)
        val halo = findViewById<View>(R.id.halo)
        val arrow = findViewById<View>(R.id.ivArrow)

        // Butang "bernafas" (2.2s)
        val breathe = ObjectAnimator.ofPropertyValuesHolder(
            btn,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.04f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.04f)
        ).apply {
            duration = 1100
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
        loopAnims += breathe
        // Gelang mengembang & pudar (2.2s)
        loopAnims += ObjectAnimator.ofPropertyValuesHolder(
            halo,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.12f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.5f),
            PropertyValuesHolder.ofFloat(View.ALPHA, 0.55f, 0f)
        ).apply {
            duration = 2200
            repeatCount = ValueAnimator.INFINITE
            interpolator = DecelerateInterpolator()
            start()
        }
        // Anak panah bergerak ke kanan (nudge 1.1s)
        loopAnims += ObjectAnimator.ofFloat(arrow, View.TRANSLATION_X, 0f, dp(6f), 0f).apply {
            duration = 1100
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }

        // Tekan: melantun ("boing") + bunyi, kemudian ke Login
        btn.setOnClickListener {
            btn.isEnabled = false
            breathe.pause()
            playTone(320.0, 640.0, 180)
            ObjectAnimator.ofPropertyValuesHolder(
                btn,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 0.88f, 1.08f, 0.97f, 1f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.08f, 0.94f, 1.02f, 1f)
            ).apply {
                duration = 450
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        startActivity(Intent(this@WelcomeActivity, LoginActivity::class.java))
                        btn.isEnabled = true
                        breathe.resume()
                    }
                })
                start()
            }
        }
    }

    override fun onDestroy() {
        ivPets.removeCallbacks(goBackToSleep)
        zzAnims.forEach { it.cancel() }
        loopAnims.forEach { it.cancel() }
        audio.shutdownNow()
        super.onDestroy()
    }
}
