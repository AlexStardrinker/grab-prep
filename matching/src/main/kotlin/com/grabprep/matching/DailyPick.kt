package com.grabprep.matching

import java.time.LocalDateTime

/** What people want to eat at a given hour. */
enum class MealSlot(val filter: RecipeFilter) {
    BREAKFAST(RecipeFilter(meals = setOf(MealType.BREAKFAST))),
    LUNCH(RecipeFilter(lunchOnly = true)),
    SWEET(RecipeFilter(meals = setOf(MealType.SWEET))),
    DINNER(RecipeFilter()),
}

/** A day and a part of it: the suggestion stays the same for as long as this does. */
data class MealTime(val day: Long, val slot: MealSlot) {
    companion object {
        /** A new day starts at 4, so a late-night snack still belongs to the evening before. */
        private const val DAY_STARTS = 4

        fun at(now: LocalDateTime): MealTime = MealTime(
            day = now.minusHours(DAY_STARTS.toLong()).toLocalDate().toEpochDay(),
            slot = when (now.hour) {
                in DAY_STARTS..10 -> MealSlot.BREAKFAST
                in 11..14 -> MealSlot.LUNCH
                in 15..16 -> MealSlot.SWEET
                else -> MealSlot.DINNER
            },
        )
    }
}

/**
 * The meal of the day, for this time of day. It is always a dish needing nothing the kitchen lacks;
 * only when there is none, the dish using the most of the kitchen. A different one each day when
 * there are several. Nothing is saved: the same day, time and kitchen always give the same dish.
 */
object DailyPick {
    /** Not so many that the pick stops being a good match. */
    private const val MAX_CHOICES = 14

    /** A Christmas or July 4th dish is an odd suggestion on an ordinary day. */
    private val HOLIDAY = Regex(
        """\b(christmas|xmas|thanksgiving|halloween|easter|valentine|hanukkah|passover|new year|st\.? patrick|july 4|4th of july|fourth of july)""",
        RegexOption.IGNORE_CASE,
    )

    /** [ranked] is the whole collection as [RecipeMatcher.rank] orders it for this kitchen. */
    fun pick(ranked: List<RecipeMatch>, time: MealTime): RecipeMatch? {
        val fitting = ranked.filter { time.slot.filter.accepts(it.recipe) }
        val complete = fitting.filter { it.missing.isEmpty() }
        val choices = if (complete.isNotEmpty()) {
            usualDishes(complete).sortedByDescending { it.usedCount }.take(MAX_CHOICES)
        } else {
            mostIngredients(usualDishes(fitting))
        }
        if (choices.isEmpty()) return null
        return choices[Math.floorMod(time.day, choices.size.toLong()).toInt()]
    }

    /** Leaves out side dishes (not a meal) and holiday dishes, unless nothing else is left. */
    private fun usualDishes(matches: List<RecipeMatch>): List<RecipeMatch> =
        matches.filter { it.recipe.meal != MealType.SIDE && !HOLIDAY.containsMatchIn(it.recipe.title) }.ifEmpty { matches }

    /** The dishes using the most of the kitchen; among those, the ones needing the least. */
    private fun mostIngredients(matches: List<RecipeMatch>): List<RecipeMatch> {
        val most = matches.maxOfOrNull { it.usedCount } ?: return emptyList()
        val using = matches.filter { it.usedCount == most }
        val least = using.minOf { it.missingCount }
        return using.filter { it.missingCount == least }.take(MAX_CHOICES)
    }
}
