package com.grabprep.app.billing

import com.grabprep.matching.MealSlot
import com.grabprep.matching.MealType
import com.grabprep.matching.Recipe
import com.grabprep.matching.RecipeIngredient
import com.grabprep.matching.RecipeMatcher
import org.junit.Assert.assertEquals
import org.junit.Test

class FreeTierTest {
    private fun recipe(id: String, meal: MealType = MealType.MAIN, lunch: Boolean = false) =
        Recipe(id, id, listOf(RecipeIngredient("eggs")), meal = meal, lunch = lunch)

    private fun picks(vararg recipes: Recipe) = FreeTier.picks(RecipeMatcher(recipes.toList()).rank(listOf("eggs")))

    @Test
    fun oneFreeRecipeForEachMeal() {
        val picks = picks(
            recipe("a roast"), recipe("b stew"),
            recipe("c sandwich", lunch = true), recipe("d wrap", lunch = true),
            recipe("e omelette", MealType.BREAKFAST), recipe("f porridge", MealType.BREAKFAST),
            recipe("g cake", MealType.SWEET),
        )
        assertEquals(mapOf(MealSlot.DINNER to "a roast", MealSlot.LUNCH to "c sandwich", MealSlot.BREAKFAST to "e omelette"), picks)
    }

    @Test
    fun lunchAndDinnerAreDifferentRecipes() {
        val picks = picks(recipe("a sandwich", lunch = true), recipe("b salad", lunch = true))
        assertEquals("a sandwich", picks[MealSlot.DINNER])
        assertEquals("b salad", picks[MealSlot.LUNCH])
    }

    @Test
    fun aSideDishOnlyWhenThereIsNoMeal() {
        assertEquals("b roast", picks(recipe("a slaw", MealType.SIDE), recipe("b roast"))[MealSlot.DINNER])
        assertEquals("a slaw", picks(recipe("a slaw", MealType.SIDE))[MealSlot.DINNER])
    }

    @Test
    fun freeListsAndSearchShowOnlyTheFreeRecipes() {
        val found = FreeTier.limit(listOf("d", "b", "z"), free = listOf("a", "b"), unlocked = false) { it }
        assertEquals(listOf("b"), found.visible)
        assertEquals(2, found.hiddenCount)
    }

    @Test
    fun unlockShowsEverything() {
        val found = FreeTier.limit(listOf("d", "b", "z"), free = emptyList(), unlocked = true) { it }
        assertEquals(FreeTier.Limited(listOf("d", "b", "z"), 0), found)
    }
}
