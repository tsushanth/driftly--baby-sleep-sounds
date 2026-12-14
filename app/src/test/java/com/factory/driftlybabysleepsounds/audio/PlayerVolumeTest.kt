package com.factory.driftlybabysleepsounds.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerVolumeTest {
    @Test
    fun noFadeAndFullFocusKeepsUserVolume() {
        assertEquals(0.8f, playerVolume(0.8f, fadeFactor = 1f, focusFactor = 1f), 0.0001f)
    }

    @Test
    fun focusMuteSilencesRegardlessOfFade() {
        assertEquals(0f, playerVolume(0.8f, fadeFactor = 1f, focusFactor = 0f), 0.0001f)
        assertEquals(0f, playerVolume(0.8f, fadeFactor = 0.5f, focusFactor = 0f), 0.0001f)
    }

    @Test
    fun duckAndFadeMultiply() {
        assertEquals(0.24f, playerVolume(0.8f, fadeFactor = 1f, focusFactor = FOCUS_DUCK_FACTOR), 0.0001f)
        assertEquals(0.12f, playerVolume(0.8f, fadeFactor = 0.5f, focusFactor = FOCUS_DUCK_FACTOR), 0.0001f)
    }

    @Test
    fun resultIsClampedToValidRange() {
        assertEquals(1f, playerVolume(1.5f, fadeFactor = 1f, focusFactor = 1f), 0.0001f)
        assertEquals(0f, playerVolume(-0.2f, fadeFactor = 1f, focusFactor = 1f), 0.0001f)
    }
}
