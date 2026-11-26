package com.example.memorize.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Gestor de feedback tátil e vibrações discretas para avisar quando um ponto de interesse
 * está próximo ou quando há mudança de sala.
 */
class VibrationManager(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    /**
     * Vibração dupla discreta quando se aproxima de uma obra / ponto de interesse BLE.
     */
    fun vibrateExhibitDetected() {
        if (vibrator?.hasVibrator() == true) {
            val timings = longArrayOf(0, 120, 100, 120)
            val amplitudes = intArrayOf(0, VibrationEffect.DEFAULT_AMPLITUDE, 0, VibrationEffect.DEFAULT_AMPLITUDE)
            val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
            vibrator.vibrate(effect)
        }
    }

    /**
     * Vibração simples para alerta ou mudança de sala.
     */
    fun vibrateAlert() {
        if (vibrator?.hasVibrator() == true) {
            val effect = VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE)
            vibrator.vibrate(effect)
        }
    }

    /**
     * Feedback tátil leve ao premir botões acessíveis.
     */
    fun vibrateClick() {
        if (vibrator?.hasVibrator() == true) {
            val effect = VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE)
            vibrator.vibrate(effect)
        }
    }
}
