package com.grabprep.matching

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeSearchTest {
    private val curry = Recipe("1", "Chicken Curry", listOf(RecipeIngredient("chicken"), RecipeIngredient("coconut milk")))
    private val brulee = Recipe("2", "Crème Brûlée", listOf(RecipeIngredient("cream"), RecipeIngredient("eggs")))

    @Test fun prefixOfTitleWord() = assertTrue(RecipeSearch.matches(curry, RecipeSearch.words("chick")))

    @Test fun anyOrderAllWords() {
        assertTrue(RecipeSearch.matches(curry, RecipeSearch.words("curry  Chicken")))
        assertFalse(RecipeSearch.matches(curry, RecipeSearch.words("chicken soup")))
    }

    @Test fun foodsCount() = assertTrue(RecipeSearch.matches(curry, RecipeSearch.words("coconut")))

    @Test fun accentsAndCaseIgnored() = assertTrue(RecipeSearch.matches(brulee, RecipeSearch.words("CREME brulee")))

    @Test fun middleOfWordDoesNotMatch() = assertFalse(RecipeSearch.matches(curry, RecipeSearch.words("icken")))

    @Test fun blankMatchesAll() {
        assertEquals(emptyList<String>(), RecipeSearch.words("  ,  "))
        assertTrue(RecipeSearch.matches(curry, emptyList()))
    }

    @Test fun titleHitOnlyLooksAtTitle() {
        assertTrue(RecipeSearch.titleHit(curry, RecipeSearch.words("curry")))
        assertFalse(RecipeSearch.titleHit(curry, RecipeSearch.words("coconut")))
    }
}
