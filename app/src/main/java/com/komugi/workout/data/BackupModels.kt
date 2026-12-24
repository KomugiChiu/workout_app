package com.komugi.workout.data

import java.util.Base64
import kotlinx.serialization.Serializable

@Serializable
data class BackupFile(
    val version: Int = BACKUP_VERSION,
    val exportedAt: Long = 0L,
    val exercises: List<BackupExercise> = emptyList(),
    val menus: List<BackupMenu> = emptyList(),
    val menuExercises: List<BackupMenuExercise> = emptyList(),
    val sessions: List<BackupSession> = emptyList(),
    val entries: List<BackupEntry> = emptyList(),
    val sets: List<BackupSet> = emptyList(),
    val bodyMetrics: List<BackupBodyMetric> = emptyList()
) {
    companion object {
        const val BACKUP_VERSION = 2
    }
}

fun BackupFile.requireImportable() {
    require(version in 1..BackupFile.BACKUP_VERSION) {
        "備份版本 $version 不受支援，請更新 App 後再匯入。"
    }
    require(exercises.isNotEmpty()) {
        "備份檔沒有動作資料，已取消匯入。"
    }
    require(sets.all { it.loadCount in 1..2 && (it.meters == null || (it.meters.isFinite() && it.meters >= 0)) } &&
        exercises.all { it.defaultRestSec == null || it.defaultRestSec in 0..600 }
    ) { "備份檔的計量或休息設定無效。" }
    val exerciseIds = exercises.map { it.id }.toSet()
    val menuIds = menus.map { it.id }.toSet()
    val sessionIds = sessions.map { it.id }.toSet()
    val entryIds = entries.map { it.id }.toSet()
    require(exerciseIds.size == exercises.size && menuIds.size == menus.size &&
        sessionIds.size == sessions.size && entryIds.size == entries.size &&
        sets.map { it.id }.toSet().size == sets.size &&
        exercises.distinctBy { it.name }.size == exercises.size &&
        bodyMetrics.distinctBy { it.dateEpochDay }.size == bodyMetrics.size &&
        bodyMetrics.distinctBy { it.id }.size == bodyMetrics.size &&
        menuExercises.filter { it.id != 0L }.groupingBy { it.id }.eachCount().values.all { it == 1 }
    ) { "備份檔含重複資料，已取消匯入。" }
    require(entries.all { it.sessionId in sessionIds } && sets.all { it.entryId in entryIds } &&
        menuExercises.all { it.menuId in menuIds && it.exerciseId in exerciseIds }
    ) { "備份檔缺少對應的訓練、菜單或動作，已取消匯入。" }
}

@Serializable
data class BackupExercise(
    val id: Long,
    val name: String,
    val parts: String? = null,
    val videoUrl: String? = null,
    val guideId: String? = null,
    val isCustom: Boolean = false,
    val createdAt: Long = 0L,
    val equipment: String? = null,
    val location: String? = null,
    val movementType: String? = null,
    val difficulty: String? = null,
    val instructions: String? = null,
    val warning: String? = null,
    val favorite: Boolean = false,
    val defaultRestSec: Int? = null,
    val personalNote: String? = null,
    val aliases: String? = null
)

@Serializable
data class BackupMenu(
    val id: String,
    val name: String,
    val subtitle: String? = null,
    val note: String? = null,
    val orderIndex: Int = 0,
    val isCustom: Boolean = false,
    val isTemplate: Boolean = false,
    val isReference: Boolean = false
)

@Serializable
data class BackupMenuExercise(
    val id: Long = 0L,
    val menuId: String,
    val exerciseId: Long,
    val orderIndex: Int = 0,
    val equipment: String? = null,
    val targetSets: String? = null,
    val targetReps: String? = null,
    val restSec: String? = null,
    val supersetKey: String? = null,
    val slotKey: String? = null,
    val role: String? = null,
    val laterality: String? = null,
    val pattern: String? = null
)

@Serializable
data class BackupSession(
    val id: Long,
    val dateEpochDay: Long,
    val menuId: String? = null,
    val menuName: String? = null,
    val note: String? = null,
    val startedAt: Long? = null,
    val finishedAt: Long? = null
)

@Serializable
data class BackupEntry(
    val id: Long,
    val sessionId: Long,
    val name: String,
    val equipment: String? = null,
    val targetParts: String? = null,
    val exerciseId: Long? = null,
    val orderIndex: Int = 0,
    val targetSets: String? = null,
    val targetReps: String? = null,
    val restSec: String? = null,
    val videoUrl: String? = null,
    val guideAsset: String? = null,
    val supersetKey: String? = null
)

@Serializable
data class BackupSet(
    val id: Long,
    val entryId: Long,
    val setIndex: Int,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val durationSec: Int? = null,
    val isBodyweight: Boolean = false,
    val loadCount: Int = 1,
    val rightCount: Int? = null,
    val steps: Int? = null,
    val meters: Double? = null,
    val resistance: String? = null,
    val holdSec: Int? = null
)

@Serializable
data class BackupBodyMetric(
    val id: Long,
    val dateEpochDay: Long,
    val weightKg: Double? = null,
    val bodyFatPercent: Double? = null,
    val note: String? = null,
    val createdAt: Long = 0L
)

fun ExerciseEntity.toBackup(): BackupExercise = BackupExercise(
    id = id,
    name = name,
    parts = parts,
    videoUrl = videoUrl,
    guideId = guideId,
    isCustom = isCustom,
    createdAt = createdAt,
    equipment = equipment,
    location = location,
    movementType = movementType,
    difficulty = difficulty,
    instructions = instructions,
    warning = warning,
    favorite = favorite,
    defaultRestSec = defaultRestSec,
    personalNote = personalNote,
    aliases = aliases
)

fun BackupExercise.toEntity(): ExerciseEntity = ExerciseEntity(
    id = id,
    name = name,
    parts = parts,
    videoUrl = videoUrl,
    guideId = guideId,
    isCustom = isCustom,
    createdAt = createdAt,
    equipment = equipment,
    location = location,
    movementType = movementType,
    difficulty = difficulty,
    instructions = instructions,
    warning = warning,
    favorite = favorite,
    defaultRestSec = defaultRestSec,
    personalNote = personalNote,
    aliases = aliases
)

fun MenuEntity.toBackup(): BackupMenu = BackupMenu(
    id = id,
    name = name,
    subtitle = subtitle,
    note = note,
    orderIndex = orderIndex,
    isCustom = isCustom,
    isTemplate = isTemplate,
    isReference = isReference
)

fun BackupMenu.toEntity(): MenuEntity = MenuEntity(
    id = id,
    name = name,
    subtitle = subtitle,
    note = note,
    orderIndex = orderIndex,
    isCustom = isCustom,
    isTemplate = isTemplate,
    isReference = isReference
)

fun MenuExerciseEntity.toBackup(): BackupMenuExercise = BackupMenuExercise(
    id = id,
    menuId = menuId,
    exerciseId = exerciseId,
    orderIndex = orderIndex,
    equipment = equipment,
    targetSets = targetSets,
    targetReps = targetReps,
    restSec = restSec,
    supersetKey = supersetKey,
    slotKey = slotKey,
    role = role,
    laterality = laterality,
    pattern = pattern
)

fun BackupMenuExercise.toEntity(): MenuExerciseEntity = MenuExerciseEntity(
    id = id,
    menuId = menuId,
    exerciseId = exerciseId,
    orderIndex = orderIndex,
    equipment = equipment,
    targetSets = targetSets,
    targetReps = targetReps,
    restSec = restSec,
    supersetKey = supersetKey,
    slotKey = slotKey,
    role = role,
    laterality = laterality,
    pattern = pattern
)

fun SessionEntity.toBackup(): BackupSession = BackupSession(
    id = id,
    dateEpochDay = dateEpochDay,
    menuId = menuId,
    menuName = menuName,
    note = note,
    startedAt = startedAt,
    finishedAt = finishedAt
)

fun BackupSession.toEntity(): SessionEntity = SessionEntity(
    id = id,
    dateEpochDay = dateEpochDay,
    menuId = menuId,
    menuName = menuName,
    note = note,
    startedAt = startedAt,
    finishedAt = finishedAt
)

fun EntryEntity.toBackup(): BackupEntry = BackupEntry(
    id = id,
    sessionId = sessionId,
    name = name,
    equipment = equipment,
    targetParts = targetParts,
    exerciseId = exerciseId,
    orderIndex = orderIndex,
    targetSets = targetSets,
    targetReps = targetReps,
    restSec = restSec,
    videoUrl = videoUrl,
    guideAsset = guideAsset,
    supersetKey = supersetKey
)

fun BackupEntry.toEntity(): EntryEntity = EntryEntity(
    id = id,
    sessionId = sessionId,
    name = name,
    equipment = equipment,
    targetParts = targetParts,
    exerciseId = exerciseId,
    orderIndex = orderIndex,
    targetSets = targetSets,
    targetReps = targetReps,
    restSec = restSec,
    videoUrl = videoUrl,
    guideAsset = guideAsset,
    supersetKey = supersetKey
)

fun SetEntity.toBackup(): BackupSet = BackupSet(
    id = id,
    entryId = entryId,
    setIndex = setIndex,
    weightKg = weightKg,
    reps = reps,
    durationSec = durationSec,
    isBodyweight = isBodyweight,
    loadCount = loadCount,
    rightCount = rightCount,
    steps = steps,
    meters = meters,
    resistance = resistance,
    holdSec = holdSec
)

fun BackupSet.toEntity(): SetEntity = SetEntity(
    id = id,
    entryId = entryId,
    setIndex = setIndex,
    weightKg = weightKg,
    reps = reps,
    durationSec = durationSec,
    isBodyweight = isBodyweight,
    loadCount = loadCount,
    rightCount = rightCount,
    steps = steps,
    meters = meters,
    resistance = resistance,
    holdSec = holdSec
)

fun BodyMetricEntity.toBackup(): BackupBodyMetric = BackupBodyMetric(
    id = id,
    dateEpochDay = dateEpochDay,
    weightKg = weightKg,
    bodyFatPercent = bodyFatPercent,
    note = note,
    createdAt = createdAt
)

fun BackupBodyMetric.toEntity(): BodyMetricEntity = BodyMetricEntity(
    id = id,
    dateEpochDay = dateEpochDay,
    weightKg = weightKg,
    bodyFatPercent = bodyFatPercent,
    note = note,
    createdAt = createdAt
)

// 分段保存，避免單一資料列超過 Android CursorWindow 的讀取上限。
internal fun encodeRestore(text: String): List<String> =
    Base64.getEncoder().encodeToString(text.toByteArray()).chunked(256 * 1024)

internal fun decodeRestore(chunks: List<String>): String =
    Base64.getDecoder().decode(chunks.joinToString("")).decodeToString()
