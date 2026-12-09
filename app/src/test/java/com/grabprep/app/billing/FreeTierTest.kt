package com.grabprep.app.billing

import com.grabprep.app.billing.FreeTier.Category
import com.grabprep.matching.MealType
import com.grabprep.matching.Recipe
import com.grabprep.matching.RecipeIngredient
import com.grabprep.matching.RecipeMatcher
import org.junit.Assert.assertEquals
import org.junit.Test

class FreeTierTest {
    private fun recipe(id: String, meal: MealType = MealType.MAIN, lunch: Boolean = false) =
        Recipe(id, id, listOf(RecipeIngredient("eggs")), meal = meal, lunch = lunch)

    private fun picks(recipes: List<Recipe>) = FreeTier.picks(RecipeMatcher(recipes).rank(listOf("eggs")))

    @Test
    fun threeFreeRecipesInEachCategory() {
        fun four(name: String, meal: MealType = MealType.MAIN, lunch: Boolean = false) =
            (1..4).map { recipe("$name$it", meal, lunch) }
        fun three(name: String) = (1..3).map { "$name$it" }
        val all = four("a roast") + four("b sandwich", lunch = true) + four("c omelette", MealType.BREAKFAST) +
            four("d cake", MealType.SWEET) + four("e juice", MealType.DRINK) + four("f sauce", MealType.BASICS)
        assertEquals(
            mapOf(
                Category.DINNER to three("a roast"),
                Category.LUNCH to three("b sandwich"),
                Category.BREAKFAST to three("c omelette"),
                Category.SWEET to three("d cake"),
                Category.DRINKS to three("e juice"),
                Category.BASICS to three("f sauce"),
            ),
            picks(all),
        )
    }

    @Test
    fun lunchAndDinnerAreDifferentRecipes() {
        val picks = picks((1..5).map { recipe("sandwich$it", lunch = true) })
        assertEquals(listOf("sandwich1", "sandwich2", "sandwich3"), picks[Category.DINNER])
        assertEquals(listOf("sandwich4", "sandwich5"), picks[Category.LUNCH])
    }

    @Test
    fun sideDishesOnlyFillTheGaps() {
        val picks = picks(
            listOf(recipe("a slaw", MealType.SIDE), recipe("b rice", MealType.SIDE), recipe("c roast"), recipe("d stew")),
        )
        assertEquals(listOf("c roast", "d stew", "a slaw"), picks[Category.DINNER])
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
