package com.komugi.workout.ui.log

import com.komugi.workout.data.*
import com.komugi.workout.ui.components.ExerciseMeta
import com.komugi.workout.util.TargetParser
import java.io.File
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class MeasurementTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val menuEntries by lazy {
        json.decodeFromString<List<Menu>>(File("src/main/assets/menus.json").readText()).flatMap { it.exercises }
    }

    private fun draft(name: String, gear: String, target: String?, prior: SetEntity? = null): SetEntity {
        val row = EntryUi(EntryEntity(sessionId = 1, name = name, equipment = gear, targetReps = target), emptyList())
        val history = prior?.let { exerciseHistories(listOf(PreviousSetRow(1, 2, 3, it)))[1] }
        return measuredDefault(row, history)
    }

    @Test fun allBundledMovementsAreSearchable() {
        val extra = json.decodeFromString<List<ExtraExercise>>(File("src/main/assets/exercises_extra.json").readText())
        val names = (menuEntries.map { it.name } + extra.map { it.name }).toSet()
        assertEquals(names, movements.keys)
        assertTrue(movements.values.all { it.terms.isNotBlank() && it.pattern.isNotBlank() })
        val press = ExerciseEntity(name = "啞鈴臥推", aliases = "推胸")
        assertTrue(press.matchesName("bench-press"))
        assertTrue(press.matchesName("推胸"))
        assertTrue(ExerciseEntity(name = "平板支撐").matchesName("棒式"))
    }

    @Test fun allWeightRangesStartAtLowerValue() {
        val ranges = menuEntries.mapNotNull { it.equipment }.filter { Regex("""\d+[–-]\d+kg""").containsMatchIn(it) }
        assertTrue(ranges.isNotEmpty())
        ranges.forEach { gear ->
            assertEquals(gear, Regex("""\d+""").find(gear)!!.value.toDouble(), TargetParser.kgFromEquipment(gear))
        }
        assertEquals(2.5, TargetParser.kgFromEquipment("2.5～5 公斤"))
        assertNull(TargetParser.kgFromEquipment("30kg 帶"))
    }

    @Test fun plankAndHoldsUseSeconds() {
        assertEquals("30 秒", ExerciseEntity(name = "平板支撐").defaultTarget())
        assertEquals("30 秒", normalizeTarget("伸展", "30-sec hold"))
        val plank = draft("側平板支撐", "自重", "30 秒")
        assertNull(plank.reps)
        assertEquals(30, plank.durationSec)
        assertEquals(60, plank.totalSeconds)
        assertTrue(plank.isBodyweight)
        val hold = draft("三停三頭肌伸展", "啞鈴 2–5kg", "1（每點 10 秒）")
        assertEquals(1, hold.reps)
        assertEquals(10, hold.holdSec)
        assertNull(hold.durationSec)
        assertEquals(1, draft("三停彎舉", "啞鈴", "6–10").holdSec)
    }

    @Test fun carryUsesStepsOrDistanceAndNeverAddsReps() {
        val suitcase = draft("行李箱搬運", "8kg 壺鈴", "40 步/邊")
        assertEquals(80, suitcase.totalSteps)
        assertNull(suitcase.reps)
        assertEquals(0.0, suitcase.volumeKg, 0.0)
        val farmer = draft("雙邊農夫行走", "啞鈴 8–10kg×2", "30–40 公尺")
        assertEquals(30.0, farmer.meters)
        assertEquals(16.0, farmer.totalLoad)
        assertNull(farmer.reps)
        assertTrue(farmer.performance().contains("公尺"))
        assertTrue(SetEntity(entryId = 1, setIndex = 1, meters = 2.0).isRecorded)
    }

    @Test fun dualLoadAndSidesCountIndependently() {
        val split = draft("保加利亞分腿蹲", "4–6kg×2", "10")
        assertEquals(4.0, split.weightKg)
        assertEquals(8.0, split.totalLoad)
        assertEquals(10, split.rightCount)
        assertEquals(152.0, split.copy(rightCount = 9).volumeKg, 0.0)
        val single = draft("單手啞鈴划船", "8kg", "10/邊")
        assertEquals(160.0, single.volumeKg, 0.0)
    }

    @Test fun bandDoesNotInflatePrOrVolume() {
        val band = draft("踩帶深蹲", "30kg 帶", "10")
        assertEquals("30kg 帶", band.resistance)
        assertNull(band.weightKg)
        assertEquals(0.0, band.copy(weightKg = 30.0).volumeKg, 0.0)
        assertNull(band.totalLoad)
    }

    @Test fun previousMeasurementsWinOverMenuDefaults() {
        val old = draft("啞鈴臥推", "10kg×2", "12")
        assertEquals(old, draft("啞鈴臥推", "6–8kg×2", "8", old))
        val bike = draft("室內腳踏車", "腳踏車", "60 秒").copy(meters = 280.5)
        assertEquals(bike, draft("室內腳踏車", "腳踏車", "30 秒", bike))
        val best = exerciseHistories(listOf(PreviousSetRow(1,2,3,bike))).getValue(1)
        assertEquals(listOf("單組 300 公尺"), best.records(listOf(bike.copy(meters = 300.0))))
    }

    @Test fun substitutionsReplaceUnitsAndKeepSessionStructure() {
        val plank = MenuExerciseRow(1, "m", 1, 2, "自重", "3", "30 秒", "60",
            "平板支撐", "核心", null, null, "a")
        val press = ExerciseEntity(id = 2, name = "啞鈴臥推", equipment = "8kg×2")
        val changed = plank.withExercise(press)
        assertEquals("10", changed.targetReps)
        assertEquals("8kg×2", changed.equipment)
        assertEquals("a", changed.supersetKey)
        assertEquals("3", changed.targetSets)
        assertEquals("60", changed.restSec)
        assertEquals("30 公尺", changed.withExercise(ExerciseEntity(name = "雙邊農夫行走")).targetReps)
        assertEquals("30 秒", changed.withExercise(ExerciseEntity(name = "平板支撐")).targetReps)
        val push = ExerciseEntity(id = 3, name = "伏地挺身")
        assertEquals(listOf(push), ExerciseMeta.alternativesFor(press,
            listOf(push, press, ExerciseEntity(id = 4, name = "彈力帶划船"))))
    }

    @Test fun legacyMenuTargetsAndPerSideLabelsAreExplicit() {
        assertEquals("30 秒", normalizeTarget("平板支撐", "12", "plan-flex"))
        assertEquals("12 秒", normalizeTarget("平板支撐", "12", "custom"))
        assertEquals("8/邊", normalizeTarget("保加利亞分腿蹲", "8"))
        assertTrue(menuEntries.filter { it.name.contains("保加利亞分腿蹲") }.all { it.reps!!.contains("/邊") })
        assertTrue(menuEntries.none { it.reps?.contains("sec hold") == true })
    }

    @Test fun oldBackupsDoNotDoubleLegacyWeights() {
        val v1 = json.decodeFromString<BackupFile>("""{"version":1,"exercises":[{"id":1,"name":"啞鈴臥推"}],
            "sessions":[{"id":1,"dateEpochDay":1}],"entries":[{"id":1,"sessionId":1,"name":"啞鈴臥推"}],
            "sets":[{"id":1,"entryId":1,"setIndex":1,"weightKg":12,"reps":10}]}""")
        v1.requireImportable()
        assertEquals(120.0, v1.sets.single().toEntity().volumeKg, 0.0)
        assertFalse(v1.exercises.single().favorite)
    }

    @Test fun newBackupKeepsPreferencesAndAllMeasurementFields() {
        val exercise = ExerciseEntity(1,"自訂", isCustom = true, favorite = true, personalNote = "筆記",
            defaultRestSec = 0, aliases = "別名")
        val sets = listOf(
            draft("行李箱搬運", "8kg 壺鈴", "40 步/邊"),
            draft("雙邊農夫行走", "8kg×2", "30 公尺"),
            draft("踩帶深蹲", "30kg 帶", "10"),
            draft("三停三頭肌伸展", "2kg", "1（每點 10 秒）")
        ).mapIndexed { i, set -> set.copy(id = i + 1L, entryId = 1L, setIndex = i + 1) }
        val file = BackupFile(exercises = listOf(exercise.toBackup()), sets = sets.map { it.toBackup() },
            sessions = listOf(BackupSession(1, 1)), entries = listOf(BackupEntry(1, 1, "自訂")))
        val restored = json.decodeFromString<BackupFile>(json.encodeToString(file))
        restored.requireImportable()
        assertEquals(exercise, restored.exercises.single().toEntity())
        assertEquals(sets, restored.sets.map { it.toEntity() })
        assertThrows(IllegalArgumentException::class.java) {
            restored.copy(sets = listOf(restored.sets.first().copy(loadCount = 3))).requireImportable()
        }
    }
}
