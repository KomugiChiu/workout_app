package com.komugi.workout.ui.log

import com.komugi.workout.data.EntryEntity
import com.komugi.workout.data.EntrySetCount
import com.komugi.workout.data.EntryUi
import com.komugi.workout.data.PreviousSetRow
import com.komugi.workout.data.SessionEntity
import com.komugi.workout.data.SetEntity
import org.junit.Assert.*
import org.junit.Test

class WorkoutProgressTest {
    private fun set(weight: Double = 20.0, reps: Int = 10) =
        SetEntity(entryId = 1, setIndex = 1, weightKg = weight, reps = reps)

    private val empty = SetEntity(entryId = 1, setIndex = 1)

    private fun row(id: Long, done: Int, goal: String? = "2", group: String? = null) =
        EntryUi(
            EntryEntity(id = id, sessionId = 1, name = "臥推", targetSets = goal,
                restSec = "60", supersetKey = group),
            List(done) { set().copy(entryId = id, setIndex = it + 1) }
        )

    @Test
    fun placeholdersReserveTargetsButDoNotCountAsWorkOrRest() {
        val entry = row(1, 0, null).copy(sets = listOf(empty, empty, empty))
        assertEquals(3, entry.goal)
        assertTrue(entry.recorded.isEmpty())
        assertEquals(0.0, Calories.entryKcal(entry, 70.0), 0.0)
        assertNull(restAfterSet(RestSettings(), true, 1, listOf(EntrySetCount(entry.entry, 0))))
        assertEquals(0, Calories.restSeconds(entry.copy(sets = listOf(empty, set(), empty))))
        assertEquals(1, entry.copy(sets = listOf(empty, empty.copy(isBodyweight = true))).recorded.size)
    }

    @Test
    fun nextSetUsesPersistedProgressAndHonorsSupersetRounds() {
        val first = row(1, 0, "2", "A")
        val second = row(2, 0, "1", "A")
        val third = row(3, 0)
        val start = listOf(first, second, third)
        assertEquals(first, nextExercise(start))
        assertEquals(second, nextExercise(start, afterId = 1))
        val resumed = listOf(row(1, 1, "2", "A"), second, third)
        assertEquals(second, nextExercise(resumed))
        assertEquals(1L, nextExercise(resumed, afterId = 2)?.entry?.id)
        assertEquals(third, nextExercise(listOf(row(1, 2), row(2, 1, "1"), third)))
        assertNull(nextExercise(listOf(row(1, 3), row(2, 2, "2–3"))))
    }

    @Test
    fun unrelatedExercisesDoNotAlternate() {
        val entries = listOf(row(1, 1), row(2, 0))
        assertEquals(1L, nextExercise(entries)?.entry?.id)
        assertEquals(2L, nextExercise(entries, 1)?.entry?.id)
    }

    @Test
    fun savedTimeDoesNotGrowAfterFinishOrBecomeNegative() {
        val session = SessionEntity(dateEpochDay = 1, startedAt = 2000)
        assertEquals(13, session.elapsedSeconds(15_900))
        assertEquals(0, session.elapsedSeconds(100))
        assertEquals(10, session.copy(finishedAt = 12_000).elapsedSeconds(100_000))
    }

    private val history = exerciseHistories(listOf(
        PreviousSetRow(1, 3, 5, set(22.0, 8)),
        PreviousSetRow(1, 3, 5, set(21.0, 7)),
        PreviousSetRow(1, 2, 4, set(25.0, 12)),
        PreviousSetRow(2, 2, 4, set(100.0, 10))
    )).getValue(1)

    @Test
    fun previousSessionMatchesSetNumberAndFallsBackToCurrentSession() {
        assertEquals(2, history.previous.size)
        assertEquals(22.0, suggestedSet(row(1, 0), history).weight!!, 0.0)
        assertEquals(7, suggestedSet(row(1, 1), history).count)
        assertEquals(20.0, suggestedSet(row(1, 2), history).weight!!, 0.0)
        assertEquals(10, suggestedSet(row(1, 2), null).count)
    }

    @Test
    fun timedBodyweightExercisePrefillsSecondsWithoutRepsOrWeight() {
        val item = row(1, 0)
        val timed = item.copy(entry = item.entry.copy(equipment = "自重", targetReps = "45 秒"))
        assertEquals(SetDraft(null, 45, true, true), suggestedSet(timed, null))
    }

    @Test
    fun recordsUseAllHistoryAndBestSingleSessionVolume() {
        assertEquals(25.0, history.bestWeight, 0.0)
        assertEquals(323.0, history.bestVolume, 0.0)
        assertTrue(history.records(listOf(set(25.0, 12))).isEmpty())
        assertEquals(listOf("重量 26 kg"), history.records(listOf(set(26.0, 5))))
        assertEquals(listOf("單組 13 下"), history.records(listOf(set(10.0, 13))))
        assertEquals(listOf("訓練量 400 kg"), history.records(listOf(set(), set())))
        assertTrue(history.records(listOf(empty.copy(durationSec = 90))).isEmpty())
    }

    @Test
    fun durationRecordIgnoresTiesAndNeverAssignsWeightToBodyweight() {
        val entry = empty.copy(isBodyweight = true, durationSec = 60)
        val timed = exerciseHistories(listOf(PreviousSetRow(1, 1, 1, entry))).getValue(1)
        assertTrue(timed.records(listOf(entry)).isEmpty())
        assertEquals(listOf("單組 61 秒"), timed.records(listOf(entry.copy(durationSec = 61))))
        assertEquals("自重 × 60 秒", entry.performance())
    }
}
