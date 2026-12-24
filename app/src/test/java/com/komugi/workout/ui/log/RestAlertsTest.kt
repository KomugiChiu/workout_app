package com.komugi.workout.ui.log

import org.junit.Assert.*
import org.junit.Test

class RestAlertsTest {
    private val settings = RestSettings(lastThree = true)

    @Test
    fun adjustmentToZeroMatchesNaturalExpiryAndDoesNotRepeat() {
        val adjusted = RestCountdown(10, 10_000).adjust(-15, 2_000)
        val expected = RestAlert(sound = true, vibrationMs = 400L)
        assertEquals(expected, settings.alertOnChange(1, 0, false))
        assertEquals(expected, settings.alertOnChange(8, adjusted.remaining(2_000), adjusted.paused))
        assertEquals(expected, settings.alertOnChange(20, 0, false))
        assertNull(settings.alertOnChange(0, 0, false))
        assertNull(settings.alertOnChange(0, 15, false))
    }

    @Test
    fun shortTimerWarnsAtThreeWithoutRepeatingOnPauseOrResume() {
        assertEquals(RestAlert(false, 60L), settings.alertOnChange(null, 3, false))
        assertNull(settings.alertOnChange(3, 3, true))
        assertNull(settings.alertOnChange(3, 3, false))
        assertNull(settings.alertOnChange(17, 2, true))
        assertEquals(RestAlert(false, 60L), settings.alertOnChange(3, 2, false))
        assertNull(settings.copy(lastThree = false).alertOnChange(2, 1, false))
    }

    @Test
    fun preferencesSelectExactlyTheEnabledOutputs() {
        for (sound in listOf(true, false)) for (vibration in listOf(true, false)) {
            val calls = mutableListOf<String>()
            val options = settings.copy(sound = sound, vibration = vibration)
            options.alertOnChange(1, 0, false)?.dispatch(
                { calls.add("sound"); "played" },
                { calls.add("vibrate $it"); "sent" },
                { fail(it.message) }
            )
            val expected = mutableListOf<String>()
            if (sound) expected.add("sound")
            if (vibration) expected.add("vibrate 400")
            assertEquals(expected, calls)
        }
    }

    @Test
    fun soundFailureDoesNotPreventVibrationAndBothFailuresAreReported() {
        val errors = mutableListOf<String>()
        var duration = 0L
        val feedback = RestAlert(true, 400).dispatch(
            { error("speaker") },
            { duration = it; throw SecurityException("motor") },
            { errors.add(it.message.orEmpty()) }
        )
        assertEquals(400L, duration)
        assertEquals(listOf("speaker", "motor"), errors)
        assertTrue(feedback.contains("音效"))
        assertTrue(feedback.contains("震動"))
    }

    @Test
    fun chimeHasTwoAudiblePulsesAndASilentGap() {
        val samples = restChime()
        assertEquals(18_000, samples.size)
        assertTrue(samples.take(6_240).max() > 10_000)
        assertTrue(samples.slice(6_240 until 8_640).all { it.toInt() == 0 })
        assertTrue(samples.drop(8_640).max() > 10_000)
        assertTrue(samples.all { it.toInt() in -12_000..12_000 })
    }
}
