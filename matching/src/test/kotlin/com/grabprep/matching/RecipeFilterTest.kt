package com.grabprep.matching

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeFilterTest {
    private fun recipe(meal: MealType, minutes: Int? = null) =
        Recipe(id = meal.code, title = meal.code, ingredients = emptyList(), meal = meal, minutes = minutes)

    @Test
    fun defaultListIsDinnerOnly() {
        val filter = RecipeFilter()
        assertTrue(filter.accepts(recipe(MealType.MAIN)))
        assertTrue(filter.accepts(recipe(MealType.SIDE)))
        assertFalse(filter.accepts(recipe(MealType.SWEET)))
        assertFalse(filter.accepts(recipe(MealType.DRINK)))
        assertFalse(filter.accepts(recipe(MealType.BASICS)))
    }

    @Test
    fun timeLimitLeavesOutUnknownTimes() {
        val quick = RecipeFilter(maxMinutes = 30)
        assertTrue(quick.accepts(recipe(MealType.MAIN, 25)))
        assertFalse(quick.accepts(recipe(MealType.MAIN, 45)))
        assertFalse(quick.accepts(recipe(MealType.MAIN, null)))
    }

    @Test
    fun readsDatabaseCodes() {
        assertEquals(MealType.SWEET, MealType.fromCode("sweet"))
        assertEquals(MealType.MAIN, MealType.fromCode(null))
        assertEquals(MealType.MAIN, MealType.fromCode("unknown"))
    }
}
