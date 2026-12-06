package com.grabprep.matching

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeMatcherTest {
    private fun recipe(title: String, vararg ingredients: String, optional: List<String> = emptyList()) =
        Recipe(
            id = title,
            title = title,
            ingredients = ingredients.map { RecipeIngredient(it) } + optional.map { RecipeIngredient(it, optional = true) },
        )

    private val omelette = recipe("Omelette", "eggs", "butter", "salt", "pepper", optional = listOf("chives"))
    private val friedRice = recipe("Fried rice", "rice", "eggs", "green onions", "soy sauce", "carrot", "peas", "oil")
    private val tomatoPasta = recipe("Tomato pasta", "pasta", "tomatoes", "garlic", "olive oil", "basil")
    private val toast = recipe("Toast", "bread", "butter")
    private val caprese = recipe("Caprese", "tomato", "mozzarella", "basil", "olive oil")

    private val all = listOf(omelette, friedRice, tomatoPasta, toast, caprese)

    @Test fun showsWhatIsMissing() {
        val match = RecipeMatcher(listOf(friedRice)).rank(listOf("Rice", "Eggs", "Carrots")).single()
        assertEquals(listOf("rice", "eggs", "carrot"), match.used)
        assertEquals(listOf("green onions", "soy sauce", "peas"), match.missing)
        assertEquals(listOf("oil"), match.staples)
        assertFalse(match.readyToCook)
    }

    @Test fun staplesAndOptionalIngredientsAreNeverMissing() {
        val match = RecipeMatcher(listOf(omelette)).rank(listOf("eggs", "butter")).single()
        assertEquals(emptyList<String>(), match.missing)
        assertEquals(listOf("salt", "pepper"), match.staples)
        assertTrue(match.readyToCook)
    }

    @Test fun staplesCanBeSwitchedOff() {
        val match = RecipeMatcher(listOf(omelette))
            .rank(listOf("eggs", "butter"), MatchOptions(assumeStaples = false)).single()
        assertEquals(listOf("salt", "pepper"), match.missing)
    }

    @Test fun bellPepperIsNotAStaple() {
        val stirFry = recipe("Stir fry", "chicken", "bell pepper")
        val match = RecipeMatcher(listOf(stirFry)).rank(listOf("chicken")).single()
        assertEquals(listOf("bell pepper"), match.missing)
    }

    @Test fun readyToCookComesFirstThenMostUsed() {
        // Has eggs, butter, tomatoes, basil, garlic.
        val ranked = RecipeMatcher(all).rank(listOf("eggs", "butter", "tomatoes", "basil", "garlic"))
        assertEquals(
            // Omelette: 0 missing. Then 1 missing: Tomato pasta uses 3, Caprese uses 2, Toast uses 1.
            // Fried rice uses 1 but misses 5, so it comes last.
            listOf("Omelette", "Tomato pasta", "Caprese", "Toast", "Fried rice"),
            ranked.map { it.recipe.title },
        )
        assertEquals(listOf(true, true, true, true, false), ranked.map { it.readyToCook })
    }

    @Test fun notReadyRecipesAreSortedByHowMuchOfYourFoodTheyUse() {
        val big = recipe("Big", "a", "b", "c", "x", "y", "z")
        val small = recipe("Small", "a", "x", "y")
        val ranked = RecipeMatcher(listOf(small, big)).rank(listOf("a", "b", "c"))
        assertEquals(listOf("Big", "Small"), ranked.map { it.recipe.title })
    }

    @Test fun recipesUsingNothingAreHidden() {
        val ranked = RecipeMatcher(all).rank(listOf("bread"))
        assertEquals(listOf("Toast"), ranked.map { it.recipe.title })
        val shown = RecipeMatcher(all).rank(listOf("bread"), MatchOptions(hideRecipesUsingNothing = false))
        assertEquals(all.size, shown.size)
    }

    @Test fun emptyPantryGivesNoResults() {
        assertTrue(RecipeMatcher(all).rank(emptyList()).isEmpty())
    }

    @Test fun specificFoodCoversGeneralOne() {
        val cheesyToast = recipe("Cheese toast", "bread", "cheese")
        val match = RecipeMatcher(listOf(cheesyToast)).rank(listOf("bread", "Cheddar cheese")).single()
        assertEquals(emptyList<String>(), match.missing)
    }

    @Test fun compoundFoodDoesNotCoverItsLastWord() {
        val match = RecipeMatcher(listOf(toast)).rank(listOf("bread", "peanut butter")).single()
        assertEquals(listOf("butter"), match.missing)
        val crunchy = RecipeMatcher(listOf(toast)).rank(listOf("bread", "crunchy peanut butter")).single()
        assertEquals(listOf("butter"), crunchy.missing)
    }

    @Test fun aliasesAndPluralsMatchAcrossPantryAndRecipe() {
        val match = RecipeMatcher(listOf(friedRice))
            .rank(listOf("rice", "egg", "scallion", "soy sauce", "carrots", "pea")).single()
        assertEquals(emptyList<String>(), match.missing)
    }

    @Test fun duplicateIngredientLinesCountOnce() {
        val r = recipe("Double", "egg", "Eggs", "milk")
        val match = RecipeMatcher(listOf(r)).rank(listOf("eggs")).single()
        assertEquals(listOf("egg"), match.used)
        assertEquals(listOf("milk"), match.missing)
    }

    @Test fun coverageCountsStaples() {
        val match = RecipeMatcher(listOf(omelette)).rank(listOf("eggs")).single()
        // eggs + salt + pepper of eggs, butter, salt, pepper
        assertEquals(0.75, match.coverage, 1e-9)
    }
}
