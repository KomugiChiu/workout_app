package com.komugi.workout.ui.log

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 到時與設定頁試播共用同一個輸出，倒數通知本身保持靜音。 */
internal class RestAlerts(private val context: Context, private val scope: CoroutineScope) {
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private var playback: Job? = null

    private val vibrator: Vibrator?
        get() = if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    fun deliver(alert: RestAlert): String = alert.dispatch(::play, ::vibrate) { error ->
        Log.w("RestAlerts", "Unable to play rest reminder", error)
    }

    fun preview(sound: Boolean): String {
        val result = deliver(RestAlert(sound, if (sound) null else 400L))
        val filter = context.getSystemService(NotificationManager::class.java)?.currentInterruptionFilter
        val warning = when (filter) {
            NotificationManager.INTERRUPTION_FILTER_NONE -> "勿擾模式已禁止所有提示。"
            NotificationManager.INTERRUPTION_FILTER_PRIORITY -> "請確認勿擾模式允許鬧鐘。"
            else -> ""
        }
        return listOf(result, warning).filter { it.isNotEmpty() }.joinToString(" ")
    }

    private fun play(): String {
        val manager = context.getSystemService(AudioManager::class.java)
        if (manager != null && (manager.isStreamMute(AudioManager.STREAM_ALARM) ||
                manager.getStreamVolume(AudioManager.STREAM_ALARM) == 0)) {
            return "鬧鐘音量為零或已靜音，請調高後再試。"
        }
        playback?.cancel()
        try {
            playChime()
        } catch (error: RuntimeException) {
            Log.w("RestAlerts", "AudioTrack unavailable, using tone generator", error)
            val tone = ToneGenerator(AudioManager.STREAM_ALARM, 75)
            try {
                check(tone.startTone(ToneGenerator.TONE_PROP_ACK, 300))
            } catch (error: RuntimeException) {
                tone.release()
                throw error
            }
            playback = scope.launch {
                try { delay(500) } finally { tone.release() }
            }
        }
        return "已送出音效測試。若沒聽到，請檢查鬧鐘音量與音訊輸出。"
    }

    private fun playChime() {
        val samples = restChime()
        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build())
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            check(track.write(samples, 0, samples.size) == samples.size)
            track.play()
        } catch (error: RuntimeException) {
            track.release()
            throw error
        }
        playback = scope.launch {
            try {
                delay(samples.size * 1000L / SAMPLE_RATE + 300)
            } finally {
                track.release()
            }
        }
    }

    private fun vibrate(ms: Long): String {
        val motor = vibrator
        if (motor == null || !motor.hasVibrator()) return "裝置沒有可用的震動器。"
        val effect = if (ms == 400L) {
            VibrationEffect.createWaveform(longArrayOf(0, 200, 140, 200), -1)
        } else {
            VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            motor.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            motor.vibrate(effect, attributes)
        }
        return "已送出震動測試。若沒感覺，請檢查系統的震動強度。"
    }
}

private const val SAMPLE_RATE = 24000

/** 兩段短音，起落各漸變 10 ms，避免爆音。 */
internal fun restChime(): ShortArray = ShortArray(SAMPLE_RATE * 3 / 4) { i ->
    val t = i.toDouble() / SAMPLE_RATE
    val local = if (t < 0.36) t else t - 0.36
    val length = if (t < 0.36) 0.26 else 0.39
    val frequency = if (t < 0.36) 740.0 else 988.0
    val envelope = (min(local, length - local) / 0.01).coerceIn(0.0, 1.0)
    (sin(2 * PI * frequency * local) * envelope * 12000).toInt().toShort()
}
