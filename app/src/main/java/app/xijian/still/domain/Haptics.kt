package app.xijian.still.domain

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class HapticKind { LIGHT, START, PAUSE, COMPLETE, WARN }

fun performHaptic(context: Context, kind: HapticKind) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31) {
        val mgr = context.getSystemService(VibratorManager::class.java)
        mgr?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    } ?: return
    if (!vibrator.hasVibrator()) return
    try {
        if (Build.VERSION.SDK_INT >= 29) {
            val effect = when (kind) {
                HapticKind.LIGHT -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                HapticKind.START -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                HapticKind.PAUSE -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                HapticKind.COMPLETE -> VibrationEffect.createWaveform(longArrayOf(0, 28, 70, 36, 90, 48), -1)
                HapticKind.WARN -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
            }
            vibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(if (kind == HapticKind.COMPLETE) 40 else 18)
        }
    } catch (_: Exception) {
    }
}
