package com.factory.driftlybabysleepsounds.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

/** Undo re-saves a deleted mix from parseSounds(), so the spec must round-trip exactly. */
class MixSoundsSpecTest {
    @Test
    fun restoredMixKeepsSameSoundsAndVolumes() {
        val configs = listOf(MixSoundConfig("rain", 0.35f), MixSoundConfig("white_noise", 1.0f))
        val deleted = MixEntity(id = 7, name = "Nap", soundsSpec = configs.toSoundsSpec(), createdAt = 1L)

        val restoredSpec = deleted.parseSounds().toSoundsSpec()

        assertEquals(configs, deleted.parseSounds())
        assertEquals(deleted.soundsSpec, restoredSpec)
    }
}
