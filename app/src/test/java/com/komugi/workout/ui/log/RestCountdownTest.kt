package com.komugi.workout.ui.log

import com.komugi.workout.data.EntryEntity
import com.komugi.workout.data.EntrySetCount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RestCountdownTest {
    private val settings = RestSettings(seconds = 75)

    private fun row(id: Long, count: Int, rest: String?, target: String = "3") = EntrySetCount(
        EntryEntity(
            id = id, sessionId = 1, name = "臥推", restSec = rest,
            targetSets = target, supersetKey = "A"
        ),
        count
    )

    private fun single(rest: String?) = restAfterSet(settings, true, 1, listOf(row(1, 2, rest)))

    @Test
    fun menuOverridesManualDurationWithoutChangingIt() {
        assertEquals(RestPlan(90, "臥推 · 第 2 / 3 組"), single("90 秒"))
        assertEquals(75, single(null)?.seconds)
        assertEquals(75, single("盡量短")?.seconds)
        assertEquals(5, single("5")?.seconds)
        assertEquals(600, single("9999")?.seconds)
    }

    @Test
    fun zeroRestDoesNotStartTimer() {
        assertNull(single("0"))
        assertNull(single("0 秒"))
        assertNull(single("直上"))
    }

    @Test
    fun menuRangeUsesFirstValueAndItsUnit() {
        assertEquals(120, single("2–3 分")?.seconds)
        assertEquals(120, single("2 分鐘")?.seconds)
        assertEquals(60, single("60–90s")?.seconds)
        assertEquals(45, single("45 秒→2 分")?.seconds)
    }

    @Test
    fun otherDatesAndManualModeIgnoreSetSaves() {
        val counts = listOf(row(1, 1, "60"))
        assertNull(restAfterSet(settings, false, 1, counts))
        assertNull(restAfterSet(settings.copy(automatic = false), true, 1, counts))
    }

    @Test
    fun roundWaitsForEachExerciseEvenWhenLoggedOutOfOrder() {
        val rows = listOf(row(1, 2, "0"), row(2, 1, "0"), row(3, 2, "90"))
        assertNull(restAfterSet(settings, true, 3, rows))
        val complete = rows.map { it.copy(recorded = 2) }
        assertEquals(RestPlan(90, "超級組 A · 第 2 輪"), restAfterSet(settings, true, 2, complete))
        assertNull(restAfterSet(settings, true, 1, listOf(row(1, 1, "60"), row(2, 1, "0"))))
    }

    @Test
    fun shorterExerciseDoesNotBlockLongerExerciseOnceItsTargetIsMet() {
        val longer = row(1, 3, "45")
        assertNull(restAfterSet(settings, true, 1, listOf(longer, row(2, 1, "60", "2"))))
        assertEquals(45, restAfterSet(settings, true, 1, listOf(longer, row(2, 2, "60", "2")))?.seconds)
        assertNull(restAfterSet(settings, true, 1, listOf(longer, row(2, 2, "60", "2–3"))))
    }

    @Test
    fun extraRoundStillWaitsForPartner() {
        val extra = listOf(row(1, 4, "60"), row(2, 3, "60"))
        assertNull(restAfterSet(settings, true, 1, extra))
    }

    @Test
    fun pausePreservesFractionalSecondsAcrossLongGap() {
        val paused = RestCountdown(60, 60_000).togglePause(15_750)
        assertTrue(paused.paused)
        assertEquals(45, paused.remaining(700_000))
        val running = paused.togglePause(700_000)
        assertFalse(running.paused)
        assertEquals(45, running.remaining(700_249))
        assertEquals(44, running.remaining(700_250))
        assertEquals(0, running.remaining(744_250))
    }

    @Test
    fun pausedAdjustmentsStayPausedAndNeverGoNegative() {
        val paused = RestCountdown(30, 30_000).togglePause(20_000)
        val extended = paused.adjust(15, 50_000)
        assertTrue(extended.paused)
        assertEquals(25, extended.remaining(90_000))
        assertEquals(45, extended.totalSec)
        val done = paused.adjust(-15, 50_000)
        assertFalse(done.paused)
        assertEquals(0, done.remaining(50_000))
    }

    @Test
    fun runningAdjustmentAndRestartUseCorrectProgress() {
        val timer = RestCountdown(60, 60_000).adjust(-15, 10_000)
        assertEquals(45, timer.totalSec)
        assertEquals(35, timer.remaining(10_000))
        val restarted = timer.adjust(15, 90_000)
        assertEquals(15, restarted.totalSec)
        assertEquals(15, restarted.remaining(90_000))
        assertEquals(0, restarted.remaining(105_000))
    }

    @Test
    fun soundAndVibrationAreIndependentAndOnlyPlayAtSelectedTimes() {
        val silent = settings.copy(sound = false, lastThree = true)
        assertFalse(silent.shouldPlaySound(0))
        assertEquals(400L, silent.vibrationMs(0))
        assertNull(silent.vibrationMs(4))
        for (second in 1..3) {
            assertNull(settings.vibrationMs(second))
            assertEquals(60L, silent.vibrationMs(second))
        }
        val soundOnly = settings.copy(vibration = false, lastThree = true)
        assertTrue(soundOnly.shouldPlaySound(0))
        assertFalse(soundOnly.shouldPlaySound(1))
        assertNull(soundOnly.vibrationMs(0))
        assertNull(soundOnly.vibrationMs(2))
    }
}
