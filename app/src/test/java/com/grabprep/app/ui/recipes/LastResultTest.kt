package com.grabprep.app.ui.recipes

import org.junit.Assert.assertEquals
import org.junit.Test

class LastResultTest {
    private var runs = 0
    private val cache = LastResult<List<String>, Int>()

    private fun size(foods: List<String>) = cache.get(foods) {
        runs++
        foods.size
    }

    @Test
    fun sameInputIsWorkedOutOnce() {
        assertEquals(1, size(listOf("eggs")))
        assertEquals(1, size(listOf("eggs")))
        assertEquals(1, runs)
    }

    @Test
    fun changedInputIsWorkedOutAgain() {
        size(listOf("eggs"))
        assertEquals(2, size(listOf("eggs", "bread")))
        assertEquals(1, size(listOf("eggs")))
        assertEquals(3, runs)
    }
}
