package com.obsidianroll.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.obsidianroll.R

enum class GameSound { ROLL, IMPACT, STRONG, WEAK, MISS, CLICK }

/**
 * Dice sounds (SoundPool) + haptics (Vibrator). The UI never touches these classes
 * directly — the view model calls [vibrate]/[play] based on the user's settings.
 */
class FeedbackManager(context: Context) {

    private val appContext = context.applicationContext

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val sounds: Map<GameSound, Int> = mapOf(
        GameSound.ROLL to soundPool.load(appContext, R.raw.dice_rattle, 1),
        GameSound.IMPACT to soundPool.load(appContext, R.raw.dice_impact, 1),
        GameSound.STRONG to soundPool.load(appContext, R.raw.verdict_strong, 1),
        GameSound.WEAK to soundPool.load(appContext, R.raw.verdict_weak, 1),
        GameSound.MISS to soundPool.load(appContext, R.raw.verdict_miss, 1),
        GameSound.CLICK to soundPool.load(appContext, R.raw.click, 1),
    )

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun play(sound: GameSound, enabled: Boolean) {
        if (!enabled) return
        sounds[sound]?.let { id -> soundPool.play(id, 1f, 1f, 1, 0, 1f) }
    }

    /** Short buzz for dice impacts; stronger buzz for verdicts. */
    fun vibrate(enabled: Boolean, strong: Boolean = false) {
        if (!enabled) return
        val v = vibrator ?: return
        val effect = if (strong) {
            VibrationEffect.createWaveform(longArrayOf(0, 60, 80, 120), -1)
        } else {
            VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        v.vibrate(effect)
    }

    fun release() {
        soundPool.release()
    }
}
