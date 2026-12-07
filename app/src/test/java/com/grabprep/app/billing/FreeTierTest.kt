package com.grabprep.app.billing

import org.junit.Assert.assertEquals
import org.junit.Test

class FreeTierTest {
    private val ranked = (1..10).toList()

    @Test
    fun freeVersionShowsOnlyTheBestMatches() {
        val limited = FreeTier.limit(ranked, unlocked = false)
        assertEquals(ranked.take(FreeTier.FREE_RECIPE_SUGGESTIONS), limited.visible)
        assertEquals(ranked.size - FreeTier.FREE_RECIPE_SUGGESTIONS, limited.hiddenCount)
    }

    @Test
    fun unlockShowsEverything() {
        assertEquals(FreeTier.Limited(ranked, 0), FreeTier.limit(ranked, unlocked = true))
    }

    @Test
    fun fewMatchesHideNothing() {
        val few = ranked.take(FreeTier.FREE_RECIPE_SUGGESTIONS)
        assertEquals(FreeTier.Limited(few, 0), FreeTier.limit(few, unlocked = false))
    }

    @Test
    fun freeSearchOnlyFindsTheFreeRecipes() {
        val browse = listOf("a", "b", "c", "d", "e")
        val found = FreeTier.search(listOf("d", "b", "z"), browse, unlocked = false) { it }
        assertEquals(listOf("b"), found.visible)
        assertEquals(2, found.hiddenCount)
    }

    @Test
    fun unlockedSearchFindsEverything() {
        val found = FreeTier.search(listOf("d", "b", "z"), listOf("a"), unlocked = true) { it }
        assertEquals(listOf("d", "b", "z"), found.visible)
        assertEquals(0, found.hiddenCount)
    }
}
