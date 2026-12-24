package com.komugi.workout.ui.log

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.komugi.workout.MainActivity
import com.komugi.workout.R
import kotlin.math.ceil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

internal data class RestState(val clock: RestCountdown, val remaining: Int)

/** App 層級的組間休息。通知只顯示進度，提示音與震動由各自的開關控制。 */
internal object RestTimer {
    private const val CHANNEL_ID = "rest_timer"
    private const val NOTIFICATION_ID = 4711

    private val _state = MutableStateFlow<RestState?>(null)
    val state = _state.asStateFlow()
    private val _settings = MutableStateFlow(RestSettings())
    val settings = _settings.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var ticker: Job? = null
    private lateinit var appContext: Context
    private lateinit var alerts: RestAlerts
    private val prefs get() = appContext.getSharedPreferences("rest_timer", Context.MODE_PRIVATE)

    fun init(context: Context) {
        appContext = context.applicationContext
        alerts = RestAlerts(appContext, scope)
        _settings.value = with(prefs) {
            RestSettings(
                seconds = getInt("seconds", 60).coerceIn(1, 600),
                automatic = getBoolean("automatic", true),
                sound = getBoolean("sound", true),
                vibration = getBoolean("vibration", true),
                lastThree = getBoolean("last_three", false),
                collapsed = getBoolean("collapsed", false)
            )
        }
        val channel = NotificationChannel(
            CHANNEL_ID, "組間休息", NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "組間休息倒數進度"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        cancelNotification()
    }

    fun previewSound(): String = alerts.preview(sound = true)

    fun previewVibration(): String = alerts.preview(sound = false)

    fun configure(value: RestSettings) {
        require(value.seconds in 1..600)
        _settings.value = value
        prefs.edit()
            .putInt("seconds", value.seconds)
            .putBoolean("automatic", value.automatic)
            .putBoolean("sound", value.sound)
            .putBoolean("vibration", value.vibration)
            .putBoolean("last_three", value.lastThree)
            .putBoolean("collapsed", value.collapsed)
            .apply()
    }

    fun start(seconds: Int = settings.value.seconds, label: String? = null) {
        val now = SystemClock.elapsedRealtime()
        show(RestCountdown(seconds, now + seconds * 1000L, label = label), now)
    }

    fun togglePause() {
        val current = state.value ?: return
        val now = SystemClock.elapsedRealtime()
        if (current.clock.remaining(now) > 0) show(current.clock.togglePause(now), now, current.remaining)
    }

    fun adjust(seconds: Int) {
        val current = state.value ?: return
        val now = SystemClock.elapsedRealtime()
        show(current.clock.adjust(seconds, now), now, current.remaining)
    }

    fun skip() {
        ticker?.cancel()
        _state.value = null
        cancelNotification()
    }

    private fun update(state: RestState, previous: Int?) {
        _state.value = state
        settings.value.alertOnChange(previous, state.remaining, state.clock.paused)?.let(alerts::deliver)
        publishNotification(state)
    }

    private fun show(clock: RestCountdown, now: Long, before: Int? = null) {
        ticker?.cancel()
        val initial = RestState(clock, clock.remaining(now))
        update(initial, before)
        if (clock.paused || initial.remaining == 0) return
        ticker = scope.launch {
            var previous = initial.remaining
            while (previous > 0) {
                val next = clock.endAt - (previous - 1) * 1000L
                delay((next - SystemClock.elapsedRealtime()).coerceAtLeast(1L))
                val remaining = clock.remaining(SystemClock.elapsedRealtime())
                if (remaining == previous) continue
                update(RestState(clock, remaining), previous)
                previous = remaining
            }
        }
    }

    private fun publishNotification(state: RestState) {
        val context = appContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val remaining = state.remaining
        val contentText = when {
            remaining == 0 -> "休息結束"
            state.clock.paused -> "已暫停 · ${formatClockText(remaining)}"
            else -> "剩餘 ${formatClockText(remaining)}"
        }
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(state.clock.label ?: "組間休息")
            .setContentText(contentText)
            .setProgress(state.clock.totalSec, remaining, false)
            .setContentIntent(openApp)
            .setOngoing(remaining > 0)
            .setSilent(true)
            .setShowWhen(false)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    private fun cancelNotification() {
        val context = appContext
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }
}

/**
 * 依結束時間與現在時間推算剩餘秒數（無條件進位，顯示與倒數遞減一致）。
 * 抽成純函式方便測試。
 */
internal fun remainingSecondsAt(endAt: Long, now: Long): Int {
    if (endAt <= 0L) return 0
    val left = endAt - now
    if (left <= 0L) return 0
    return ceil(left / 1000.0).toInt()
}

/** 秒數 →「m:ss」文字（通知與畫面共用格式）。 */
internal fun formatClockText(seconds: Int): String {
    val value = seconds.coerceAtLeast(0)
    val hours = value / 3600
    val minutes = (value % 3600) / 60
    val secs = value % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, secs)
    }
}
