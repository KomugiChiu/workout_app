package com.komugi.workout.data

import com.komugi.workout.util.TargetParser

internal enum class Measure(val label: String) {
    REPS("次數"), TIME("秒數"), STEPS("步數"), DISTANCE("公尺"), HOLD("次數＋停留"), CARDIO("時間＋距離")
}

private val searchSeparators = Regex("""[\s_－-]+""")

internal fun String.matchesTerms(keyword: String): Boolean {
    fun normalize(s: String) = s.lowercase().replace(searchSeparators, "")
    return normalize(this).contains(normalize(keyword))
}

internal fun ExerciseEntity.matchesName(keyword: String): Boolean =
    keyword.isBlank() || listOfNotNull(name, aliases, movements[name]?.terms).any { it.matchesTerms(keyword) }

internal val ExerciseEntity.pattern: String get() = movements[name]?.pattern ?: "其他"
internal val String.isBand: Boolean get() = (contains("彈力帶") || contains("kg 帶") || contains("阻力帶")) &&
    !contains("啞鈴")
internal val String.isSingleSide: Boolean
    get() = listOf("單手", "單腳", "單臂", "單腿", "單邊", "分腿蹲", "行李箱搬運", "鳥狗式", "側棒式", "側平板", "登階").any { contains(it) }

internal fun pairedLoad(name: String, equipment: String?): Boolean {
    val gear = equipment.orEmpty()
    if (Regex("[×xX*]\\s*2").containsMatchIn(gear)) return true
    if (gear.isBand || gear.contains("自重") || name.contains("單手") || name.contains("單臂")) return false
    return name in setOf("啞鈴臥推", "上斜啞鈴臥推", "啞鈴肩推", "啞鈴 RDL", "雙手啞鈴划船",
        "阿諾德推舉", "雙邊農夫行走", "啞鈴分腿蹲", "啞鈴弓步", "啞鈴後弓步", "啞鈴行走弓步", "啞鈴深蹲", "啞鈴直腿硬舉", "啞鈴硬舉", "啞鈴聳肩", "中性握地板臥推")
}

internal fun normalizeTarget(name: String, target: String?, menuId: String? = null): String? = when {
    target == null -> null
    name == "平板支撐" && menuId == "plan-flex" && target == "12" -> "30 秒"
    name.contains("保加利亞分腿蹲") && target.matches(Regex("[0-9–-]+")) -> "$target/邊"
    target.contains("sec hold", ignoreCase = true) -> TargetParser.seconds(target)?.let { "$it 秒" } ?: target
    name in setOf("平板支撐", "側平板支撐") && target.toIntOrNull() != null -> "$target 秒"
    else -> target
}

internal fun measureFor(name: String, target: String?): Measure {
    val text = target.orEmpty()
    return when {
        text.contains("每點") || name.startsWith("三停") -> Measure.HOLD
        name == "划船機" || name == "室內腳踏車" -> Measure.CARDIO
        text.contains("步") -> Measure.STEPS
        text.contains("公尺") || movements[name]?.pattern == "負重行走" -> Measure.DISTANCE
        TargetParser.seconds(text) != null -> Measure.TIME
        name.contains("平板支撐") || name.contains("側棒式") -> Measure.TIME
        else -> Measure.REPS
    }
}

internal fun ExerciseEntity.defaultTarget(): String = when {
    name == "行李箱搬運" -> "40 步/邊"
    name == "三停三頭肌伸展" -> "1（每點 10 秒）"
    name == "三停彎舉" -> "6（每點 1 秒）"
    pattern == "負重行走" -> "30 公尺"
    movementType == "STATIC" || movementType == "CARDIO" || name.contains("側棒式") ||
        name.contains("平板支撐") || name == "寬距對側手腳平板" || name in setOf("划船機", "室內腳踏車") ->
        if (name.isSingleSide) "30 秒/邊" else "30 秒"
    else -> if (name.isSingleSide) "10/邊" else "10"
}

internal fun ExerciseEntity.measureLabel(): String {
    val measure = measureFor(name, defaultTarget())
    val gear = equipment.orEmpty()
    val load = when {
        measure == Measure.CARDIO -> null
        gear.isBand -> "阻力等級"
        pairedLoad(name, gear) -> "單支重量 × 2"
        gear.contains("自重") || movementType == "BODYWEIGHT" -> "自重"
        movementType == "WEIGHTED" || name.contains("啞鈴") || name.contains("壺鈴") -> "重量 kg"
        else -> null
    }
    return listOfNotNull(load, measure.label, "左右分計".takeIf { name.isSingleSide }).joinToString(" · ")
}

internal fun MenuExerciseRow.withExercise(exercise: ExerciseEntity, gear: String? = exercise.equipment): MenuExerciseRow {
    val suggested = exercise.defaultTarget()
    val oldMeasure = measureFor(name, targetReps)
    val newMeasure = measureFor(exercise.name, suggested)
    val newTarget = when {
        oldMeasure != newMeasure || targetReps.isNullOrBlank() || newMeasure == Measure.HOLD -> suggested
        exercise.name.isSingleSide && !targetReps.contains("/") -> "$targetReps/邊"
        !exercise.name.isSingleSide -> targetReps.replace(Regex("/[邊側腿]"), "")
        else -> targetReps
    }
    return copy(
        exerciseId = exercise.id, name = exercise.name, equipment = gear, parts = exercise.parts,
        restSec = if (TargetParser.restSeconds(restSec) == 0) restSec else exercise.defaultRestSec?.toString() ?: restSec,
        videoUrl = exercise.videoUrl, guideId = exercise.guideId, targetReps = newTarget
    )
}

internal val SetEntity.totalSteps: Int get() = if (steps == null) 0 else steps + (rightCount ?: 0)
internal val SetEntity.totalReps: Int get() = (reps ?: 0) + if (reps != null) rightCount ?: 0 else 0
internal val SetEntity.totalSeconds: Int get() = (durationSec ?: 0) + if (durationSec != null && reps == null) rightCount ?: 0 else 0
internal val SetEntity.totalLoad: Double? get() =
    if (isBodyweight || !resistance.isNullOrBlank()) null else weightKg?.times(loadCount)
internal val SetEntity.volumeKg: Double get() = (totalLoad ?: 0.0) * totalReps
