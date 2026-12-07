package com.factory.driftlybabysleepsounds.ui.home

import com.factory.driftlybabysleepsounds.data.model.SoundCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterSoundsTest {
    private val all = SoundCatalog.sounds
    private val first = all[0]
    private val second = all[1]

    @Test
    fun favoritesOnly_showsOnlyStarredSounds() {
        val result = filterSounds(all, null, true, setOf(first.id, second.id))
        assertEquals(listOf(first, second), result)
    }

    @Test
    fun favoritesOnly_unstarredSoundIsRemoved() {
        val result = filterSounds(all, null, true, setOf(second.id))
        assertEquals(listOf(second), result)
    }

    @Test
    fun favoritesOnly_emptyWhenNoFavorites() {
        assertTrue(filterSounds(all, null, true, emptySet()).isEmpty())
    }

    @Test
    fun favoritesOff_filtersByCategoryAndIgnoresFavorites() {
        val category = first.category
        val result = filterSounds(all, category, false, setOf(first.id))
        assertEquals(all.filter { it.category == category }, result)
    }

    @Test
    fun favoritesOff_noCategory_showsAll() {
        assertEquals(all, filterSounds(all, null, false, emptySet()))
    }
}
