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
 * The meal of the day: one of the best matches for this time of day, a different one each day.
 * Nothing is saved: the same day, time and kitchen always give the same dish.
 */
object DailyPick {
    /** Enough for a week without a repeat, even when little is ready to cook. */
    private const val MIN_CHOICES = 7

    /** Not so many that the pick stops being a good match. */
    private const val MAX_CHOICES = 14

    /** A Christmas or July 4th dish is an odd suggestion on an ordinary day. */
    private val HOLIDAY = Regex(
        """\b(christmas|xmas|thanksgiving|halloween|easter|valentine|hanukkah|passover|new year|st\.? patrick|july 4|4th of july|fourth of july)""",
        RegexOption.IGNORE_CASE,
    )

    /** [ranked] is the whole collection as [RecipeMatcher.rank] orders it for this kitchen. */
    fun pick(ranked: List<RecipeMatch>, time: MealTime): RecipeMatch? {
        // A side dish isn't a meal. Dishes needing nothing go first, then ready ones; within each, those using more of the kitchen.
        val fitting = ranked
            .filter { time.slot.filter.accepts(it.recipe) && it.recipe.meal != MealType.SIDE && !HOLIDAY.containsMatchIn(it.recipe.title) }
            .sortedWith(
                compareByDescending<RecipeMatch> { it.missing.isEmpty() }
                    .thenByDescending { it.readyToCook }
                    .thenByDescending { it.usedCount },
            )
        if (fitting.isEmpty()) return null
        val choices = fitting.count { it.missing.isEmpty() }.coerceIn(MIN_CHOICES, MAX_CHOICES).coerceAtMost(fitting.size)
        return fitting[Math.floorMod(time.day, choices.toLong()).toInt()]
    }
}
