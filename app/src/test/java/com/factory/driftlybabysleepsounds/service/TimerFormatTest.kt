package com.factory.driftlybabysleepsounds.service

import org.junit.Assert.assertEquals
import org.junit.Test

class TimerFormatTest {

    @Test
    fun formatsMinutes() {
        assertEquals("0 min", formatTimerMinutes(0))
        assertEquals("59 min", formatTimerMinutes(59))
        assertEquals("1 h", formatTimerMinutes(60))
        assertEquals("7 h 59 min", formatTimerMinutes(479))
    }

    @Test
    fun roundsRemainingMillisUpToWholeMinutes() {
        assertEquals(0L, remainingMinutes(0))
        assertEquals(1L, remainingMinutes(1_000))
        assertEquals(1L, remainingMinutes(60_000))
        assertEquals(2L, remainingMinutes(60_001))
    }
}
