package com.subwayglass.app.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 하차 임박·도착 진동 패턴. */
class VibrationHelper(context: Context) {
    private val appContext: Context = context.applicationContext

    private fun vibrator(): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    /** 1정거장 전: 약한 두 번 진동. */
    fun gentleWarning() {
        vibrate(longArrayOf(0L, 120L, 120L, 120L))
    }

    /** 도착: 또렷한 두 번 진동. */
    fun arrivalDouble() {
        vibrate(longArrayOf(0L, 260L, 140L, 260L))
    }

    /** 버튼 피드백용 짧은 진동. */
    fun tap() {
        vibrate(longArrayOf(0L, 40L))
    }

    private fun vibrate(pattern: LongArray) {
        val v = vibrator() ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(pattern, -1)
            }
        }
    }
}
