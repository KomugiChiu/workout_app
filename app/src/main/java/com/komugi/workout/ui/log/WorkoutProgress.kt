package com.komugi.workout.ui.log

import com.komugi.workout.data.*

import com.komugi.workout.util.TargetParser
import com.komugi.workout.util.formatEpochDay
import com.komugi.workout.util.formatWeight
import java.time.LocalDate

internal val EntryUi.goal: Int
    get() = TargetParser.firstNumberAtStart(entry.targetSets)?.toInt()?.takeIf { it > 0 }
        ?: sets.size.coerceAtLeast(1)

internal fun SessionEntity.elapsedSeconds(now: Long): Int {
    val start = startedAt ?: return 0
    return (((finishedAt ?: now) - start).coerceAtLeast(0) / 1000L).toInt()
}

/** 每次從已儲存的組數推導下一項，中斷後不用另外保存游標。 */
internal fun nextExercise(entries: List<EntryUi>, afterId: Long? = null): EntryUi? {
    fun count(row: EntryUi) = row.recorded.size + if (row.entry.id == afterId) 1 else 0
    val remaining = entries.filter { count(it) < it.goal }
    val first = remaining.firstOrNull() ?: return null
    val group = first.entry.supersetKey?.takeIf { it.isNotBlank() } ?: return first
    return remaining.filter { it.entry.supersetKey == group }.minByOrNull(::count)
}

internal fun SetEntity.performance(): String = buildList {
    if (isBodyweight) add("自重")
    resistance?.let { add("阻力 $it") }
    weightKg?.let {
        add(if (loadCount == 2) "${formatWeight(it)} kg × 2（共 ${formatWeight(it * 2)} kg）" else "${formatWeight(it)} kg")
    }
    fun count(value: Int, unit: String) = if (rightCount == null) "$value $unit" else "左 $value／右 $rightCount $unit"
    reps?.let { add(count(it, "下")) }
    steps?.let { add(count(it, "步")) }
    durationSec?.let { add(if (reps == null) count(it, "秒") else "$it 秒") }
    meters?.let { add("${formatWeight(it)} 公尺") }
    holdSec?.let { add("每點 $it 秒") }
}.joinToString(if (isBodyweight && rightCount == null) " × " else " · ")

private fun List<SetEntity>.volume() = sumOf { it.volumeKg }

internal data class ExerciseHistory(
    val day: Long,
    val previous: List<SetEntity>,
    val bestWeight: Double,
    val bestReps: Int,
    val bestDuration: Int,
    val bestVolume: Double,
    val bestSteps: Int = 0,
    val bestMeters: Double = 0.0
) {
    fun reference(index: Int): String {
        val position = index.coerceIn(0, previous.lastIndex)
        val days = LocalDate.now().toEpochDay() - day
        val whenText = if (days > 0) "$days 天前" else formatEpochDay(day)
        return "上次（$whenText）第 ${position + 1} 組  ${previous[position].performance()}"
    }

    fun best(): String = buildList {
        if (bestWeight > 0) add("${formatWeight(bestWeight)} kg")
        if (bestReps > 0) add("$bestReps 下")
        if (bestSteps > 0) add("$bestSteps 步")
        if (bestMeters > 0) add("${formatWeight(bestMeters)} 公尺")
        if (bestDuration > 0) add("$bestDuration 秒")
    }.joinToString("　／　")

    fun records(sets: List<SetEntity>): List<String> = buildList {
        val weight = sets.filterNot { it.isBodyweight }.maxOfOrNull { it.totalLoad ?: 0.0 } ?: 0.0
        val reps = sets.maxOfOrNull { it.totalReps } ?: 0
        val steps = sets.maxOfOrNull { it.totalSteps } ?: 0
        val meters = sets.maxOfOrNull { it.meters ?: 0.0 } ?: 0.0
        if (bestSteps > 0 && steps > bestSteps) add("單組 $steps 步")
        if (bestMeters > 0 && meters > bestMeters) add("單組 ${formatWeight(meters)} 公尺")
        val duration = sets.maxOfOrNull { it.totalSeconds } ?: 0
        val volume = sets.volume()
        if (bestWeight > 0 && weight > bestWeight) add("重量 ${formatWeight(weight)} kg")
        if (bestReps > 0 && reps > bestReps) add("單組 $reps 下")
        if (bestDuration > 0 && duration > bestDuration) add("單組 $duration 秒")
        if (bestVolume > 0 && volume > bestVolume + 0.00001) add("訓練量 ${formatWeight(volume)} kg")
    }
}

/** 資料庫已排除本次及之後的訓練，依日期與場次由新到舊排列。 */
internal fun exerciseHistories(rows: List<PreviousSetRow>): Map<Long, ExerciseHistory> =
    rows.groupBy { it.currentId }.mapValues { (_, items) ->
        val sessions = items.groupBy({ it.historySessionId }, { it.set })
        ExerciseHistory(
            day = items.first().day,
            previous = sessions.values.first(),
            bestWeight = items.maxOf { if (it.set.isBodyweight) 0.0 else it.set.totalLoad ?: 0.0 },
            bestReps = items.maxOf { it.set.totalReps },
            bestSteps = items.maxOf { it.set.totalSteps },
            bestMeters = items.maxOf { it.set.meters ?: 0.0 },
            bestDuration = items.maxOf { it.set.totalSeconds },
            bestVolume = sessions.values.maxOf { it.volume() }
        )
    }

internal data class SetDraft(
    val weight: Double?,
    val count: Int?,
    val bodyweight: Boolean,
    val timed: Boolean
)

internal fun suggestedSet(row: EntryUi, history: ExerciseHistory?): SetDraft {
    val entry = row.entry
    val source = history?.previous?.getOrNull(row.recorded.size)
        ?: row.recorded.lastOrNull() ?: history?.previous?.lastOrNull()
    val targetSeconds = TargetParser.seconds(entry.targetReps)
    val mode = measureFor(entry.name, entry.targetReps)
    val timed = mode == Measure.TIME || mode == Measure.CARDIO ||
        (entry.targetReps.isNullOrBlank() && source?.durationSec != null && source.reps == null)
    val bodyweight = source?.isBodyweight ?: (entry.equipment?.startsWith("自重") == true || entry.equipment == "TRX")
    return SetDraft(
        weight = if (bodyweight) null else source?.weightKg ?: TargetParser.kgFromEquipment(entry.equipment),
        count = if (timed) source?.durationSec ?: targetSeconds
            else source?.reps ?: TargetParser.firstNumberAtStart(entry.targetReps)?.toInt(),
        bodyweight = bodyweight,
        timed = timed
    )
}
