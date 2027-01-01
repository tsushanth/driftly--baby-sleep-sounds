package com.factory.driftlybabysleepsounds.ui.player

import com.factory.driftlybabysleepsounds.data.local.MixSoundConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class MixSoundsSummaryTest {

    @Test
    fun listsKnownSoundNamesInOrder() {
        val sounds = listOf(MixSoundConfig("white_noise", 0.5f), MixSoundConfig("rain", 1f))
        assertEquals("White Noise, Gentle Rain", mixSoundsSummary(sounds))
    }

    @Test
    fun skipsUnknownIdsWhenSomeResolve() {
        val sounds = listOf(MixSoundConfig("gone", 0.5f), MixSoundConfig("rain", 1f))
        assertEquals("Gentle Rain", mixSoundsSummary(sounds))
    }

    @Test
    fun fallsBackToCountWhenNoIdsResolve() {
        assertEquals("1 sound", mixSoundsSummary(listOf(MixSoundConfig("gone", 1f))))
        assertEquals(
            "2 sounds",
            mixSoundsSummary(listOf(MixSoundConfig("a", 1f), MixSoundConfig("b", 1f)))
        )
        assertEquals("0 sounds", mixSoundsSummary(emptyList()))
    }
}
