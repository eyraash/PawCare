package com.example.pawcare.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator

/** Bunyi ringkas bila tekan butang. Boleh dimatikan melalui Session.soundOn. */
object Sound {
    private var generator: ToneGenerator? = null

    private fun tone(): ToneGenerator? {
        if (generator == null) {
            generator = try {
                ToneGenerator(AudioManager.STREAM_MUSIC, 70)
            } catch (e: RuntimeException) {
                null
            }
        }
        return generator
    }

    private fun play(context: Context, type: Int, durationMs: Int) {
        if (!Session(context).soundOn) return
        tone()?.startTone(type, durationMs)
    }

    fun tap(context: Context) = play(context, ToneGenerator.TONE_PROP_BEEP, 60)
    fun success(context: Context) = play(context, ToneGenerator.TONE_PROP_ACK, 150)
    fun error(context: Context) = play(context, ToneGenerator.TONE_PROP_NACK, 200)
}
