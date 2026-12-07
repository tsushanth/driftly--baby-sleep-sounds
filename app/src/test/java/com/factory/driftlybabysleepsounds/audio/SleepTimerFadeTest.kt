package com.factory.driftlybabysleepsounds.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class SleepTimerFadeTest {
    @Test
    fun fullVolumeBeforeFadeWindow() {
        assertEquals(1f, sleepTimerFadeFactor(15 * 60_000L), 0.0001f)
        assertEquals(1f, sleepTimerFadeFactor(61_000L), 0.0001f)
    }

    @Test
    fun fadesLinearlyOverLastMinute() {
        assertEquals(1f, sleepTimerFadeFactor(60_000L), 0.0001f)
        assertEquals(0.5f, sleepTimerFadeFactor(30_000L), 0.0001f)
        assertEquals(0f, sleepTimerFadeFactor(0L), 0.0001f)
    }

    @Test
    fun clampsNegativeRemaining() {
        assertEquals(0f, sleepTimerFadeFactor(-1_000L), 0.0001f)
    }
}
