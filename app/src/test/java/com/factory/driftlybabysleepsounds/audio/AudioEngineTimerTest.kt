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
}
