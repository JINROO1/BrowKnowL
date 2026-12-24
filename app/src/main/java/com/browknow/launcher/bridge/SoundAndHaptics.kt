package com.browknow.launcher.bridge

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class SoundAndHaptics(private val context: Context) {
    private var toneGen: ToneGenerator? = null

    private fun ensureTone(): ToneGenerator? {
        return toneGen ?: runCatching {
            ToneGenerator(AudioManager.STREAM_MUSIC, 38).also { toneGen = it }
        }.getOrNull()
    }

    fun play(kind: String, enabled: Boolean, dnd: Boolean, haptics: Boolean) {
        if (haptics) vibrate(kind)
        if (!enabled) return
        val allowInDnd = kind == "unlock" || kind == "grant"
        if (dnd && !allowInDnd) return

        val tone = when (kind) {
            "tap" -> ToneGenerator.TONE_PROP_BEEP
            "ok", "grant", "unlock" -> ToneGenerator.TONE_PROP_ACK
            "err" -> ToneGenerator.TONE_PROP_NACK
            "shutter" -> ToneGenerator.TONE_PROP_BEEP2
            else -> ToneGenerator.TONE_PROP_BEEP
        }
        val duration = when (kind) {
            "tap" -> 22
            "shutter" -> 45
            "err" -> 110
            else -> 60
        }
        runCatching { ensureTone()?.startTone(tone, duration) }
    }

    private fun vibrate(kind: String) {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator == null || !vibrator.hasVibrator()) return
        val ms = if (kind == "err") 42L else 14L
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        }
    }

    fun release() {
        runCatching { toneGen?.release() }
        toneGen = null
    }
}
