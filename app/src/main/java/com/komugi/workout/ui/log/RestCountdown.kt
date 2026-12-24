package com.komugi.workout.ui.log

import com.komugi.workout.data.EntrySetCount
import com.komugi.workout.util.TargetParser

internal data class RestSettings(
    val seconds: Int = 60,
    val automatic: Boolean = true,
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val lastThree: Boolean = false,
    val collapsed: Boolean = false
) {
    fun vibrationMs(remaining: Int): Long? = when {
        !vibration -> null
        remaining == 0 -> 400L
        lastThree && remaining in 1..3 -> 60L
        else -> null
    }

    fun shouldPlaySound(remaining: Int) = sound && remaining == 0
}

internal data class RestAlert(val sound: Boolean, val vibrationMs: Long?) {
    // 任一硬體輸出失敗時，另一項仍須嘗試。
    fun dispatch(
        play: () -> String,
        vibrate: (Long) -> String,
        onFailure: (RuntimeException) -> Unit
    ): String = buildList {
        if (sound) {
            try { add(play()) } catch (error: RuntimeException) {
                onFailure(error)
                add("無法播放音效，請檢查系統音效設定。")
            }
        }
        if (vibrationMs != null) {
            try { add(vibrate(vibrationMs)) } catch (error: RuntimeException) {
                onFailure(error)
                add("無法啟動震動，請檢查系統震動設定。")
            }
        }
    }.joinToString(" ")
}

internal fun RestSettings.alertOnChange(previous: Int?, remaining: Int, paused: Boolean): RestAlert? {
    if (paused || previous == remaining || (previous != null && remaining > previous)) return null
    val sound = shouldPlaySound(remaining)
    val vibration = vibrationMs(remaining)
    return if (sound || vibration != null) RestAlert(sound, vibration) else null
}

internal data class RestPlan(val seconds: Int, val label: String)

/** counts 是這次新增後，同一超級組（單一動作則只有自己）按菜單順序排列的組數。 */
internal fun restAfterSet(
    settings: RestSettings,
    isToday: Boolean,
    entryId: Long,
    counts: List<EntrySetCount>
): RestPlan? {
    if (!settings.automatic || !isToday) return null
    val added = counts.firstOrNull { it.entry.id == entryId } ?: return null
    val round = added.recorded
    if (round <= 0) return null
    // 短項目達標後不再等它。組數範圍保留至上限，避免提前拆散一輪。
    val planned = counts.filter { member ->
        val limit = member.entry.targetSets?.let { target ->
            Regex("""\d+""").findAll(target).lastOrNull()?.value?.toIntOrNull()
        }
        limit == null || limit >= round || member.recorded < limit
    }
    // 整組都超過目標時，額外一輪仍要等所有成員。
    val members = if (added in planned) planned else counts
    if (members.any { it.recorded < round }) return null
    val rest = members.last().entry.restSec?.trim()
    if (rest == "直上") return null
    val seconds = TargetParser.restSeconds(rest, minimum = 1) ?: settings.seconds
    if (seconds == 0) return null
    val label = if (members.size > 1) {
        "超級組 ${added.entry.supersetKey} · 第 ${round} 輪"
    } else {
        val target = added.entry.targetSets?.takeIf { it.toIntOrNull() != null }
        val progress = if (target == null) "$round" else "$round / $target"
        "${added.entry.name} · 第 $progress 組"
    }
    return RestPlan(seconds, label)
}

/** 使用單調時鐘，暫停時保留不足一秒的部分。 */
internal data class RestCountdown(
    val totalSec: Int,
    val endAt: Long,
    val pausedMs: Long? = null,
    val label: String? = null
) {
    val paused get() = pausedMs != null

    private fun leftMs(now: Long) = pausedMs ?: (endAt - now).coerceAtLeast(0)

    fun remaining(now: Long) = remainingSecondsAt(leftMs(now), 0L)

    fun togglePause(now: Long): RestCountdown = when {
        pausedMs != null -> copy(endAt = now + pausedMs, pausedMs = null)
        now >= endAt -> this
        else -> copy(pausedMs = leftMs(now))
    }

    fun adjust(seconds: Int, now: Long): RestCountdown {
        val left = leftMs(now)
        if (left == 0L && seconds > 0) return RestCountdown(seconds, now + seconds * 1000L, label = label)
        val adjusted = (left + seconds * 1000L).coerceAtLeast(0)
        return copy(
            totalSec = (totalSec + seconds).coerceAtLeast(1),
            endAt = now + adjusted,
            pausedMs = if (paused && adjusted > 0) adjusted else null
        )
    }
}
