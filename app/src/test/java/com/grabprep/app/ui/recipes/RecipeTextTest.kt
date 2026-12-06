package com.grabprep.app.ui.recipes

import com.grabprep.app.data.recipes.SampleRecipes
import com.grabprep.matching.RecipeMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeTextTest {
    private val matcher = RecipeMatcher(SampleRecipes.all)

    @Test
    fun sampleRecipeIdsAreUnique() {
        assertEquals(SampleRecipes.all.size, SampleRecipes.all.map { it.id }.toSet().size)
    }

    @Test
    fun describesWhatYouHaveAndWhatIsMissing() {
        val toastie = matcher.rank(listOf("bread", "cheese")).first { it.recipe.id == "grilled-cheese" }
        assertEquals("Uses bread, cheese", usesText(toastie))
        assertEquals("Needs butter", statusText(toastie))
    }

    @Test
    fun countsSeveralMissingFoods() {
        val pancakes = matcher.rank(listOf("eggs")).first { it.recipe.id == "pancakes" }
        assertEquals("Needs ${pancakes.missing.size} more", statusText(pancakes))
        assertTrue(pancakes.missing.size > 1)
    }

    @Test
    fun saysWhenNothingIsMissing() {
        val toastie = matcher.rank(listOf("bread", "cheese", "butter")).first { it.recipe.id == "grilled-cheese" }
        assertEquals("You have everything", statusText(toastie))
        assertTrue(toastie.readyToCook)
    }
}

class CookTonightTextTest {
    @Test
    fun summaryCounts() {
        assertEquals("dishes you can make now", cookableText(24, MealChip.Dinner))
        assertEquals("dish you can make now", cookableText(1, MealChip.Dinner))
        assertEquals("breakfasts you can make now", cookableText(0, MealChip.Breakfast))
        assertEquals("From 17 foods in your kitchen", summaryDetail(17, null))
        assertEquals("Using up spinach, from 1 food in your kitchen", summaryDetail(1, "spinach"))
    }

    @Test
    fun emptyFilterExplainsWhy() {
        assertEquals("No sweets match your kitchen yet", noMatchesTitle(CookControls(meal = MealChip.Sweet)))
        assertEquals("No quick dishes match your kitchen yet", noMatchesTitle(CookControls(quick = true)))
        assertEquals("No dishes use up kale yet", noMatchesTitle(CookControls(useUp = "kale")))
    }

    @Test
    fun searchSaysHowManyMatch() {
        assertEquals("1 recipe matches \"lasagne\"", searchSummary(1, "lasagne"))
        assertEquals("12 recipes match \"curry\"", searchSummary(12, "curry"))
        assertEquals("recipes", CookControls(query = "curry").noun)
        assertEquals("dinners", CookControls().noun)
    }
}

class UnlockTextTest {
    @Test
    fun countsHiddenRecipes() {
        assertEquals("1 more recipe in the full app", hiddenRecipesText(1))
        assertEquals("7 more recipes in the full app", hiddenRecipesText(7))
        assertEquals("21 more dinners in the full app", hiddenRecipesText(21, MealChip.Dinner.noun))
    }

    @Test
    fun showsPriceWhenKnown() {
        assertEquals("Unlock all recipes", unlockButtonText(null))
        assertEquals("Unlock all recipes for €3.99", unlockButtonText("€3.99"))
    }
}
