package com.grabprep.matching

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DailyPickTest {
    private fun at(day: Int, hour: Int) = MealTime.at(LocalDateTime.of(2026, 12, day, hour, 0))

    private fun recipe(id: String, meal: MealType = MealType.MAIN, lunch: Boolean = false, extra: List<String> = emptyList()) =
        Recipe(id, id, (listOf("eggs") + extra).map { RecipeIngredient(it) }, meal = meal, lunch = lunch)

    private fun ranked(recipes: List<Recipe>) = RecipeMatcher(recipes).rank(listOf("eggs"))

    @Test
    fun theHourDecidesTheMeal() {
        val wanted = mapOf(
            4 to MealSlot.BREAKFAST, 10 to MealSlot.BREAKFAST, 11 to MealSlot.LUNCH, 14 to MealSlot.LUNCH,
            15 to MealSlot.SWEET, 16 to MealSlot.SWEET, 17 to MealSlot.DINNER, 23 to MealSlot.DINNER, 3 to MealSlot.DINNER,
        )
        wanted.forEach { (hour, slot) -> assertEquals("at $hour", slot, at(7, hour).slot) }
    }

    @Test
    fun afterMidnightIsStillYesterdaysDinner() {
        assertEquals(at(7, 22), at(8, 1))
        assertNotEquals(at(7, 22).day, at(8, 4).day)
    }

    @Test
    fun picksOnlyDishesForThatTime() {
        val all = ranked(
            listOf(
                recipe("omelette", MealType.BREAKFAST),
                recipe("sandwich", lunch = true),
                recipe("custard", MealType.SWEET),
                recipe("roast"),
                recipe("nog", MealType.DRINK),
            ),
        )
        assertEquals("omelette", DailyPick.pick(all, at(7, 8))?.recipe?.id)
        assertEquals("sandwich", DailyPick.pick(all, at(7, 12))?.recipe?.id)
        assertEquals("custard", DailyPick.pick(all, at(7, 15))?.recipe?.id)
        repeat(7) { assert(DailyPick.pick(all, at(7 + it, 19))?.recipe?.id in setOf("roast", "sandwich")) }
    }

    @Test
    fun changesFromDayToDayButNotDuringTheMeal() {
        val all = ranked((1..10).map { recipe("dish$it") })
        val week = (1..7).map { DailyPick.pick(all, at(it, 18))!!.recipe.id }
        assertEquals(7, week.toSet().size)
        assertEquals(DailyPick.pick(all, at(1, 18)), DailyPick.pick(all, at(1, 21)))
    }

    @Test
    fun staysWithReadyDishesWhenThereAreEnough() {
        val ready = (1..8).map { recipe("ready$it") }
        val needsShopping = (1..8).map { recipe("shop$it", extra = listOf("saffron", "lobster")) }
        val all = ranked(ready + needsShopping)
        (1..30).forEach { assert(DailyPick.pick(all, at(it, 18))!!.readyToCook) }
    }

    @Test
    fun holidayDishesAreNotSuggested() {
        val all = ranked(listOf(recipe("Pasta Salad For July 4th"), recipe("Christmas Ham"), recipe("Roast")))
        (1..7).forEach { assertEquals("Roast", DailyPick.pick(all, at(it, 18))?.recipe?.id) }
    }

    @Test
    fun aSideDishIsNotAMeal() {
        val all = ranked(listOf(recipe("slaw", MealType.SIDE, lunch = true)))
        assertNull(DailyPick.pick(all, at(7, 12)))
        assertNull(DailyPick.pick(all, at(7, 18)))
    }

    @Test
    fun prefersDishesUsingMoreOfTheKitchen() {
        val big = (1..7).map { recipe("big$it", extra = listOf("rice", "onion")) }
        val small = (1..7).map { recipe("small$it") }
        val all = RecipeMatcher(small + big).rank(listOf("eggs", "rice", "onion"))
        // 14 ready dishes are all in the running, the bigger ones first.
        val firstWeek = (0L..6L).map { DailyPick.pick(all, MealTime(it, MealSlot.DINNER))!!.recipe.id }
        assert(firstWeek.all { it.startsWith("big") }) { "$firstWeek" }
    }

    @Test
    fun needingNothingBeatsUsingMore() {
        val complete = (1..7).map { recipe("complete$it") }
        val oneShort = (1..7).map { recipe("short$it", extra = listOf("rice", "onion", "saffron")) }
        val all = RecipeMatcher(oneShort + complete).rank(listOf("eggs", "rice", "onion"))
        (1..14).forEach { assertEquals(0, DailyPick.pick(all, at(it, 18))!!.missingCount) }
    }

    @Test
    fun nothingFittingMeansNoSuggestion() {
        assertNull(DailyPick.pick(ranked(listOf(recipe("roast"))), at(7, 8)))
        assertNull(DailyPick.pick(emptyList(), at(7, 18)))
    }
}
