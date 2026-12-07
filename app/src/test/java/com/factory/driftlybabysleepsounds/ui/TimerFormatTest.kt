package com.factory.driftlybabysleepsounds.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class TimerFormatTest {

    @Test
    fun zeroSeconds() {
        assertEquals("00:00", formatTimerRemaining(0))
    }

    @Test
    fun justUnderAnHour() {
        assertEquals("59:59", formatTimerRemaining((59 * 60 + 59) * 1000L))
    }

    @Test
    fun exactlyOneHour() {
        assertEquals("1:00:00", formatTimerRemaining(60 * 60 * 1000L))
    }

    @Test
    fun eightHours() {
        assertEquals("8:00:00", formatTimerRemaining(480 * 60 * 1000L))
    }

    @Test
    fun thirtyMinutes() {
        assertEquals("30:00", formatTimerRemaining(30 * 60 * 1000L))
    }

    @Test
    fun ninetyMinutes() {
        assertEquals("1:30:00", formatTimerRemaining(90 * 60 * 1000L))
    }
}
