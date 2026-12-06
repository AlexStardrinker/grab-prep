package com.grabprep.matching

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SwapsTest {
    @Test
    fun prefersASwapYouHave() {
        assertEquals(Swap("vinegar", youHaveIt = true), Swaps.suggest("lemon", listOf("Vinegar", "eggs")))
        assertEquals(Swap("lime", youHaveIt = false), Swaps.suggest("lemon", listOf("eggs")))
        assertNull(Swaps.suggest("saffron", listOf("eggs")))
    }
}

class StepTimersTest {
    @Test
    fun findsTimesInSteps() {
        assertEquals(listOf(25 * 60), StepTimers.find("Bake for 20-25 minutes until golden."))
        assertEquals(listOf(90 * 60), StepTimers.find("Simmer for 1 1/2 hours."))
        assertEquals(listOf(5 * 60, 30), StepTimers.find("Fry 5 minutes, then rest for 30 seconds."))
        assertEquals(emptyList<Int>(), StepTimers.find("Season to taste."))
        assertEquals(emptyList<Int>(), StepTimers.find("Marinate for 24 hours."))
    }

    @Test
    fun formatsClock() {
        assertEquals("8:00", StepTimers.format(480))
        assertEquals("0:30", StepTimers.format(30))
        assertEquals("1:30:00", StepTimers.format(5400))
    }
}

class MatchOneTest {
    @Test
    fun matchesOneRecipe() {
        val matcher = RecipeMatcher(listOf(Recipe("t", "Toastie", listOf(RecipeIngredient("bread"), RecipeIngredient("cheese"), RecipeIngredient("salt")))))
        val m = matcher.matchOne("t", listOf("bread"))!!
        assertEquals(listOf("bread"), m.used)
        assertEquals(listOf("cheese"), m.missing)
        assertEquals(listOf("salt"), m.staples)
        assertNull(matcher.matchOne("nope", listOf("bread")))
    }
}
