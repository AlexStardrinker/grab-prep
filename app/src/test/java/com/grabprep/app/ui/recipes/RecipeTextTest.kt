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

class UnlockTextTest {
    @Test
    fun countsHiddenRecipes() {
        assertEquals("1 more recipe matches your kitchen", hiddenRecipesText(1))
        assertEquals("7 more recipes match your kitchen", hiddenRecipesText(7))
    }

    @Test
    fun showsPriceWhenKnown() {
        assertEquals("Unlock all recipes", unlockButtonText(null))
        assertEquals("Unlock all recipes for €3.99", unlockButtonText("€3.99"))
    }
}
