package com.komugi.workout.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val menuId: String? = null,
    val menuName: String? = null,
    val note: String? = null,
    val startedAt: Long? = null,
    val finishedAt: Long? = null
)

@Entity(
    tableName = "entries",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class EntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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

@Entity(
    tableName = "sets",
    foreignKeys = [
        ForeignKey(
            entity = EntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("entryId")]
)
data class SetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: Long,
    val setIndex: Int,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val durationSec: Int? = null,
    val isBodyweight: Boolean = false,
    @androidx.room.ColumnInfo(defaultValue = "1") val loadCount: Int = 1,
    val rightCount: Int? = null,
    val steps: Int? = null,
    val meters: Double? = null,
    val resistance: String? = null,
    val holdSec: Int? = null
)

val SetEntity.isRecorded: Boolean
    get() = weightKg != null || reps != null || durationSec != null || isBodyweight ||
        steps != null || meters != null || rightCount != null || holdSec != null

data class PreviousSetRow(
    val currentId: Long,
    val historySessionId: Long,
    val day: Long,
    @Embedded val set: SetEntity
)

data class EntrySetCount(
    @Embedded val entry: EntryEntity,
    val recorded: Int
)

data class SessionSummary(
    @Embedded val session: SessionEntity,
    val entryCount: Int
)

/** 每個訓練動作的部位與已記錄組數，用於月曆肌群標記與近 28 天統計。 */
data class SessionEntryPartRow(
    val sessionId: Long,
    val dateEpochDay: Long,
    val entryId: Long?,
    val entryName: String?,
    val exerciseId: Long?,
    val targetParts: String?,
    val setCount: Int
)

data class TrainingPartRow(
    val sessionId: Long,
    val dateEpochDay: Long,
    val parts: String?,
    val setCount: Int
)

/** 單一動作的歷史組數（跨訓練紀錄），用於動作進度頁。 */
data class ExerciseSetRow(
    val sessionId: Long,
    val dateEpochDay: Long,
    val menuName: String?,
    val entryName: String,
    @Embedded val set: SetEntity
)

@Entity(
    tableName = "body_metrics",
    indices = [Index(value = ["dateEpochDay"], unique = true)]
)
data class BodyMetricEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val weightKg: Double? = null,
    val bodyFatPercent: Double? = null,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 動作主檔：所有動作的唯一來源（菜單動作＋自訂動作）。
 */
@Entity(
    tableName = "exercises",
    indices = [Index(value = ["name"], unique = true)]
)
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val parts: String? = null,
    val videoUrl: String? = null,
    val guideId: String? = null,
    val isCustom: Boolean = false,
    val createdAt: Long = 0,
    val equipment: String? = null,
    val location: String? = null,
    val movementType: String? = null,
    val difficulty: String? = null,
    val instructions: String? = null,
    val warning: String? = null,
    @androidx.room.ColumnInfo(defaultValue = "0") val favorite: Boolean = false,
    val defaultRestSec: Int? = null,
    val personalNote: String? = null,
    val aliases: String? = null
)

@Entity(tableName = "menus")
data class MenuEntity(
    @PrimaryKey val id: String,
    val name: String,
    val subtitle: String? = null,
    val note: String? = null,
    val orderIndex: Int = 0,
    val isCustom: Boolean = false,
    val isTemplate: Boolean = false,
    /** 純參考用書本課表：只顯示在資料頁，不出現在菜單頁 */
    val isReference: Boolean = false
)

/**
 * 菜單與動作的關聯（多對多）：同一動作可出現在多份菜單，
 * 每份菜單可各自指定器材、組數、次數與休息。
 */
@Entity(
    tableName = "menu_exercises",
    foreignKeys = [
        ForeignKey(
            entity = MenuEntity::class,
            parentColumns = ["id"],
            childColumns = ["menuId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("menuId"), Index("exerciseId")]
)
data class MenuExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val menuId: String,
    val exerciseId: Long,
    val orderIndex: Int,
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

data class MenuExerciseRow(
    val menuExerciseId: Long,
    val menuId: String,
    val exerciseId: Long,
    val orderIndex: Int,
    val equipment: String?,
    val targetSets: String?,
    val targetReps: String?,
    val restSec: String?,
    val name: String,
    val parts: String?,
    val videoUrl: String?,
    val guideId: String?,
    val supersetKey: String?,
    val slotKey: String? = null,
    val role: String? = null,
    val laterality: String? = null,
    val pattern: String? = null
)

data class MenuSummary(
    @Embedded val menu: MenuEntity,
    val exerciseCount: Int
)

@Entity(tableName = "app_meta")
data class AppMetaEntity(
    @PrimaryKey val key: String,
    val value: String
)
