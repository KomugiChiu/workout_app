package com.komugi.workout.ui.log

import com.komugi.workout.data.EntryEntity
import com.komugi.workout.data.EntryUi
import com.komugi.workout.data.SetEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EntryInfoTest {
    private val entry = EntryEntity(sessionId = 1, name = "鳥狗式")

    @Test
    fun infoIncludesPlanAndPriorPerformanceButLeavesNewRecordsOnCard() {
        val set = SetEntity(entryId = 1, setIndex = 1, weightKg = 1.0, reps = 20)
        val row = EntryUi(
            entry.copy(targetSets = "3", targetReps = "12", restSec = "60",
                equipment = "自重", targetParts = "腹橫肌、臀大肌"),
            listOf(set, SetEntity(entryId = 1, setIndex = 2))
        )
        val history = ExerciseHistory(1, listOf(set, set.copy(reps = 15), set), 1.0, 20, 0, 15.0)
        assertEquals(
            listOf("建議：3 組 × 12 · 休 60", "器材：自重", "部位：腹橫肌、臀大肌",
                history.reference(1), "各項最佳：1 kg　／　20 下"),
            row.infoLines(history)
        )
        assertEquals(listOf("訓練量 20 kg"), history.records(row.recorded))
    }

    @Test
    fun missingFieldsAndHistoryDoNotCreateEmptyLabels() {
        val row = EntryUi(entry.copy(equipment = " ", targetParts = ""), emptyList())
        assertTrue(row.infoLines(null).isEmpty())
        val partial = row.copy(entry = entry.copy(targetSets = "", targetReps = "30 秒", restSec = "0"))
        assertEquals(listOf("建議：30 秒 · 直上"), partial.infoLines(null))
    }
}
