package com.factory.driftlybabysleepsounds.audio

import com.factory.driftlybabysleepsounds.data.model.SleepTimerOption
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AudioEngineTimerTest {
    private val testScope = TestScope()
    private var now = 0L
    private var stopped = false

    @Before
    fun setUp() {
        now = 1_000_000L
        stopped = false
        AudioEngine.clock = { now }
        AudioEngine.timerScope = testScope
        AudioEngine.onAllStopped = { stopped = true }
    }

    @After
    fun tearDown() {
        AudioEngine.cancelTimer()
        AudioEngine.setFocusFactor(1f)
        AudioEngine.onAllStopped = null
    }

    /** Advances virtual time and the fake clock together, as on a device with on-time ticks. */
    private fun advance(millis: Long) {
        now += millis
        testScope.advanceTimeBy(millis)
        testScope.runCurrent()
    }

    @Test
    fun remainingTracksDeadlineMinusClock() {
        AudioEngine.startTimer(SleepTimerOption.FIFTEEN)
        assertEquals(15 * 60_000L, AudioEngine.remainingTimerMillis.value)

        advance(1000)
        assertEquals(15 * 60_000L - 1000, AudioEngine.remainingTimerMillis.value)

        // A tick that arrives 4 s late reports the true remaining time, not one tick's worth less.
        now += 4000
        advance(1000)
        assertEquals(15 * 60_000L - 6000, AudioEngine.remainingTimerMillis.value)
    }

    @Test
    fun timerStopsAtDeadlineEvenWhenTicksArriveLate() {
        AudioEngine.startTimer(SleepTimerOption.FIFTEEN)

        // The process was throttled: real time passed the deadline while only one tick ran.
        now += 15 * 60_000L
        advance(1000)

        assertTrue(stopped)
        assertNull(AudioEngine.remainingTimerMillis.value)
        assertNull(AudioEngine.activeTimerOption.value)
    }

    @Test
    fun timerStopsExactlyAtDeadline() {
        AudioEngine.startTimer(SleepTimerOption.FIFTEEN)
        repeat(15 * 60 - 1) { advance(1000) }
        assertFalse(stopped)
        assertEquals(1000L, AudioEngine.remainingTimerMillis.value)

        advance(1000)
        assertTrue(stopped)
        assertNull(AudioEngine.remainingTimerMillis.value)
    }

    @Test
    fun cancelStopsTimerWithoutStoppingPlayback() {
        AudioEngine.startTimer(SleepTimerOption.FIFTEEN)
        assertEquals(SleepTimerOption.FIFTEEN, AudioEngine.activeTimerOption.value)

        AudioEngine.cancelTimer()
        assertNull(AudioEngine.remainingTimerMillis.value)
        assertNull(AudioEngine.activeTimerOption.value)

        advance(16 * 60_000L)
        assertFalse(stopped)
        assertNull(AudioEngine.remainingTimerMillis.value)
    }

    @Test
    fun fadeStartsInLastMinuteOfDeadlineBasedTimer() {
        AudioEngine.startTimer(SleepTimerOption.FIFTEEN)
        advance(15 * 60_000L - 61_000L)
        assertEquals(1f, AudioEngine.fadeFactor, 0.0001f)

        advance(1000) // 60 s remaining: fade window opens
        assertEquals(1f, AudioEngine.fadeFactor, 0.0001f)

        advance(30_000) // 30 s remaining
        assertEquals(30_000L, AudioEngine.remainingTimerMillis.value)
        assertEquals(0.5f, AudioEngine.fadeFactor, 0.0001f)
        assertFalse(stopped)
    }

    @Test
    fun lateTickFadeFollowsDeadlineNotTickCount() {
        AudioEngine.startTimer(SleepTimerOption.FIFTEEN)

        // Throttled process: one tick lands with 15 s left, so the fade must read 0.25 right away.
        now += 15 * 60_000L - 15_000L
        advance(1000)
        assertEquals(14_000L, AudioEngine.remainingTimerMillis.value)
        assertEquals(14_000f / 60_000f, AudioEngine.fadeFactor, 0.0001f)
    }

    @Test
    fun fadeResetsWhenTimerCancelledMidFade() {
        AudioEngine.startTimer(SleepTimerOption.FIFTEEN)
        advance(15 * 60_000L - 30_000L)
        assertEquals(0.5f, AudioEngine.fadeFactor, 0.0001f)

        AudioEngine.cancelTimer()
        assertEquals(1f, AudioEngine.fadeFactor, 0.0001f)
        advance(60_000L)
        assertFalse(stopped)
        assertEquals(1f, AudioEngine.fadeFactor, 0.0001f)
    }

    @Test
    fun timerEndStopsPlaybackAndRestoresFadeFactor() {
        AudioEngine.startTimer(SleepTimerOption.FIFTEEN)
        advance(15 * 60_000L)

        assertTrue(stopped)
        assertNull(AudioEngine.remainingTimerMillis.value)
        assertNull(AudioEngine.activeTimerOption.value)
        // Next session must start at full volume, not at the faded-out 0.
        assertEquals(1f, AudioEngine.fadeFactor, 0.0001f)
    }

    @Test
    fun extendTimerMovesDeadlineWithoutRestarting() {
        AudioEngine.startTimer(SleepTimerOption.FIFTEEN)
        advance(10 * 60_000L)

        AudioEngine.extendTimer(15 * 60_000L)
        assertEquals(20 * 60_000L, AudioEngine.remainingTimerMillis.value)
        assertEquals(SleepTimerOption.FIFTEEN, AudioEngine.activeTimerOption.value)

        advance(1000)
        assertEquals(20 * 60_000L - 1000, AudioEngine.remainingTimerMillis.value)

        advance(20 * 60_000L - 2000)
        assertFalse(stopped)
        advance(1000)
        assertTrue(stopped)
        assertNull(AudioEngine.remainingTimerMillis.value)
    }

    @Test
    fun extendTimerMidFadeRestoresFullVolume() {
        AudioEngine.startTimer(SleepTimerOption.FIFTEEN)
        advance(15 * 60_000L - 30_000L)
        assertEquals(0.5f, AudioEngine.fadeFactor, 0.0001f)

        AudioEngine.extendTimer(15 * 60_000L)
        assertEquals(1f, AudioEngine.fadeFactor, 0.0001f)
        advance(1000)
        assertEquals(1f, AudioEngine.fadeFactor, 0.0001f)
        assertEquals(15 * 60_000L + 29_000L, AudioEngine.remainingTimerMillis.value)
    }

    @Test
    fun extendTimerRespectsMaxRemaining() {
        val cap = 30 * 60_000L
        AudioEngine.startTimer(SleepTimerOption.THIRTY)
        advance(5 * 60_000L)

        AudioEngine.extendTimer(15 * 60_000L, maxRemainingMs = cap)
        assertEquals(cap, AudioEngine.remainingTimerMillis.value)

        // Already at the cap: nothing changes.
        advance(1000)
        AudioEngine.extendTimer(15 * 60_000L, maxRemainingMs = cap)
        assertEquals(cap, AudioEngine.remainingTimerMillis.value)
        advance(1000)
        assertEquals(cap - 1000, AudioEngine.remainingTimerMillis.value)

        // A premium-length timer above the cap is never shortened.
        AudioEngine.startTimer(SleepTimerOption.SIXTY)
        AudioEngine.extendTimer(15 * 60_000L, maxRemainingMs = cap)
        assertEquals(60 * 60_000L, AudioEngine.remainingTimerMillis.value)
    }

    @Test
    fun extendTimerDoesNothingWithoutRunningTimer() {
        AudioEngine.extendTimer(15 * 60_000L)
        assertNull(AudioEngine.remainingTimerMillis.value)
        advance(16 * 60_000L)
        assertFalse(stopped)
    }

    @Test
    fun timerKeepsCountingWhileMutedForFocusLoss() {
        AudioEngine.startTimer(SleepTimerOption.FIFTEEN)
        AudioEngine.setFocusFactor(0f)
        advance(5 * 60_000L)
        assertEquals(10 * 60_000L, AudioEngine.remainingTimerMillis.value)
        assertEquals(0f, AudioEngine.focusFactor, 0.0001f)

        AudioEngine.setFocusFactor(1f)
        assertEquals(1f, AudioEngine.focusFactor, 0.0001f)
        assertFalse(stopped)
    }

    @Test
    fun customTimerCountsDownFromItsLengthWithNoPresetOption() {
        val total = (2 * 60 + 15) * 60_000L
        AudioEngine.startTimerMillis(total)
        assertEquals(total, AudioEngine.remainingTimerMillis.value)
        assertNull(AudioEngine.activeTimerOption.value)

        advance(1000)
        assertEquals(total - 1000, AudioEngine.remainingTimerMillis.value)
        advance(total - 2000)
        assertFalse(stopped)
        advance(1000)
        assertTrue(stopped)
        assertNull(AudioEngine.remainingTimerMillis.value)
    }

    @Test
    fun customTimerReplacesPresetAndNonPositiveCancels() {
        AudioEngine.startTimer(SleepTimerOption.FIFTEEN)
        AudioEngine.startTimerMillis(20 * 60_000L)
        assertNull(AudioEngine.activeTimerOption.value)
        assertEquals(20 * 60_000L, AudioEngine.remainingTimerMillis.value)

        AudioEngine.startTimerMillis(0L)
        assertNull(AudioEngine.remainingTimerMillis.value)
        advance(21 * 60_000L)
        assertFalse(stopped)
    }

    @Test
    fun restartingTimerMidFadeRestoresFullVolume() {
        AudioEngine.startTimer(SleepTimerOption.FIFTEEN)
        advance(15 * 60_000L - 20_000L)
        assertTrue(AudioEngine.fadeFactor < 1f)

        AudioEngine.startTimer(SleepTimerOption.THIRTY)
        assertEquals(1f, AudioEngine.fadeFactor, 0.0001f)
        assertEquals(30 * 60_000L, AudioEngine.remainingTimerMillis.value)
    }
}
