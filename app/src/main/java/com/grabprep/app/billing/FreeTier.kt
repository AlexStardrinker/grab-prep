package com.grabprep.app.billing

import com.grabprep.matching.MealSlot
import com.grabprep.matching.MealType
import com.grabprep.matching.RecipeMatch

/**
 * What the free version shows before the one-time unlock.
 *
 * Decided by Lucas (2026-12-07): free users get 3 recipes, the best breakfast, lunch and dinner
 * for their kitchen. Search finds every recipe, but only those 3 open. The meal of the day card
 * is shown to everyone but opens only with the unlock. The unlock price ($3.99) is set in Play Console. The
 * kitchen list, ingredient suggestions and quick picks stay fully free, so people can see the app
 * working before they pay.
 */
object FreeTier {
    /** Dinner chooses first, so a dish that is both goes to the list the app opens on. */
    private val FREE_MEALS = listOf(MealSlot.DINNER, MealSlot.LUNCH, MealSlot.BREAKFAST)

    /**
     * The free recipe for each meal, as recipe ids. [ranked] is the kitchen's matches, best first,
     * without "quick" or "use this up", so that those filters can't swap in other recipes.
     */
    fun picks(ranked: List<RecipeMatch>): Map<MealSlot, String> {
        val picks = LinkedHashMap<MealSlot, String>()
        for (slot in FREE_MEALS) {
            val fitting = ranked.asSequence().filter { slot.filter.accepts(it.recipe) && it.recipe.id !in picks.values }
            // A side dish only counts when there is no real meal.
            val best = fitting.firstOrNull { it.recipe.meal != MealType.SIDE } ?: fitting.firstOrNull()
            if (best != null) picks[slot] = best.recipe.id
        }
        return picks
    }

    /** Splits a list into what this user can see and how many more the unlock would show. */
    fun <T> limit(list: List<T>, free: Collection<String>, unlocked: Boolean, id: (T) -> String): Limited<T> {
        if (unlocked) return Limited(list, hiddenCount = 0)
        val visible = list.filter { id(it) in free }
        return Limited(visible, hiddenCount = list.size - visible.size)
    }

    data class Limited<T>(val visible: List<T>, val hiddenCount: Int)
}
