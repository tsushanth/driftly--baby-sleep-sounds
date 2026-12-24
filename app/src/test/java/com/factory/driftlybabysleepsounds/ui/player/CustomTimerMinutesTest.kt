package com.factory.driftlybabysleepsounds.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class CustomTimerMinutesTest {
    @Test
    fun clampsToFiveMinuteStepsBetweenFiveMinutesAndTwelveHours() {
        assertEquals(135, clampCustomTimerMinutes(135))
        assertEquals(135, clampCustomTimerMinutes(137))
        assertEquals(5, clampCustomTimerMinutes(0))
        assertEquals(5, clampCustomTimerMinutes(-55))
        assertEquals(720, clampCustomTimerMinutes(720))
        assertEquals(720, clampCustomTimerMinutes(780))
    }
}
