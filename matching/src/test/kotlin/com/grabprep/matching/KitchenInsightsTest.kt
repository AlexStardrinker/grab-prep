package com.grabprep.matching

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KitchenInsightsTest {
    private fun r(id: String, vararg foods: String) = Recipe(id, id, foods.map { RecipeIngredient(it) })

    private val recipes = listOf(
        r("omelette", "eggs", "cheese", "butter"),
        r("scrambled", "eggs", "butter", "milk"),
        r("toastie", "bread", "cheese", "butter"),
        r("french-toast", "bread", "egg", "milk"),
        r("pasta", "pasta", "tomatoes", "garlic", "cheese"),
    )
    private val matcher = RecipeMatcher(recipes)

    @Test
    fun countsDishesNeedingNothing() {
        val matches = matcher.rank(listOf("bread", "cheese", "butter"))
        assertEquals(1, KitchenInsights.cookableNow(matches))
    }

    @Test
    fun findsTheFoodThatOpensMostDishes() {
        // Have butter, milk, cheese, bread: omelette, scrambled and french toast each lack only eggs.
        val matches = matcher.rank(listOf("butter", "milk", "cheese", "bread"))
        val buy = KitchenInsights.buyOneThing(matches, matcher.foodNormalizer)
        assertEquals("eggs", buy?.food)
        assertEquals(3, buy?.newDishes)
    }

    @Test
    fun noSuggestionWhenNothingWouldHelpEnough() {
        val matches = matcher.rank(listOf("pasta", "tomatoes"))
        assertNull(KitchenInsights.buyOneThing(matches, matcher.foodNormalizer))
    }

    @Test
    fun useThisUpKeepsOnlyRecipesWithThatFood() {
        val matches = matcher.rank(listOf("eggs", "cheese", "bread", "milk"), useUp = "milk")
        assertEquals(setOf("scrambled", "french-toast"), matches.map { it.recipe.id }.toSet())
        assertTrue(matcher.rank(listOf("eggs"), useUp = "spinach").isEmpty())
    }
}
