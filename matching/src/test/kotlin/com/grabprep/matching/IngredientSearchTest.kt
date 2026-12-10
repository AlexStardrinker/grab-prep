package com.grabprep.matching

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IngredientSearchTest {
    private fun recipe(vararg ingredients: String) =
        Recipe(ingredients.joinToString(), ingredients.joinToString(), ingredients.map { RecipeIngredient(it) })

    private val recipes = listOf(
        recipe("eggs", "butter", "salt"),
        recipe("eggs", "milk", "flour", "salt"),
        recipe("eggs", "spinach", "Green onions"),
        recipe("tomatoes", "garlic", "olive oil"),
        recipe("tomato", "mozzarella", "basil"),
        recipe("ground beef", "onion", "garlic"),
    )
    private val search = IngredientSearch(recipes)

    @Test fun prefixMatchesComeFirst() {
        assertEquals(listOf("garlic", "green onions", "ground beef"), search.suggest("g"))
    }

    @Test fun forgivesOneTypoAfterExactMatches() {
        assertEquals("spinach", search.suggest("spinch").first())
        assertEquals("mozzarella", search.suggest("mozarella").first())
        assertTrue(search.suggest("xyz").isEmpty())
    }

    @Test fun allListsEveryFoodExceptExcluded() {
        val all = search.all()
        assertTrue("spinach" in all && "basil" in all)
        assertFalse("spinach" in search.all(exclude = listOf("Spinach")))
    }

    @Test fun matchesWordsInsideNames() {
        assertEquals("ground beef", search.suggest("bee").first())
        assertTrue("green onions" in search.suggest("oni"))
    }

    @Test fun moreCommonFoodsFirstWithinTheSameKindOfMatch() {
        // "tomato" is in two recipes; the spelling used most wins ("tomatoes" and "tomato" tie, shorter wins).
        assertEquals(listOf("tomato"), search.suggest("tom"))
    }

    @Test fun aliasesFindTheFood() {
        assertEquals(listOf("green onions"), search.suggest("scal"))
        assertEquals(listOf("ground beef"), search.suggest("minced"))
    }

    @Test fun excludesWhatYouAlreadyHave() {
        assertFalse("garlic" in search.suggest("g", exclude = listOf("Garlic")))
    }

    @Test fun blankQueryGivesNothing() {
        assertTrue(search.suggest("  ").isEmpty())
    }

    @Test fun quickPicksAreTheMostUsedFoodsWithoutStaples() {
        val picks = search.quickPicks(limit = 3)
        assertEquals("eggs", picks.first())
        assertFalse("salt" in picks)
        assertFalse("olive oil" in picks)
        assertEquals(3, picks.size)
    }

    @Test fun quickPicksPutRecentFirstAndSkipPantry() {
        val picks = search.quickPicks(limit = 4, exclude = listOf("egg"), recent = listOf("Basil"))
        assertEquals("basil", picks.first())
        assertFalse("eggs" in picks)
    }
}
