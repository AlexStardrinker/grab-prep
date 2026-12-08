package com.grabprep.app.billing

import com.grabprep.matching.MealType
import com.grabprep.matching.RecipeFilter
import com.grabprep.matching.RecipeMatch

/**
 * What the free version shows before the one-time unlock.
 *
 * Decided by Lucas (2026-12-08): free users get 3 recipes in each category, the best ones for
 * their kitchen. Search finds every recipe, but only those open. The meal of the day card
 * is shown to everyone but opens only with the unlock. The unlock price ($3.99) is set in Play Console. The
 * kitchen list, ingredient suggestions and quick picks stay fully free, so people can see the app
 * working before they pay.
 */
object FreeTier {
    /** One per meal chip. Dinner chooses first, so a dish that is also a lunch goes to the list the app opens on. */
    enum class Category(val filter: RecipeFilter) {
        DINNER(RecipeFilter()),
        LUNCH(RecipeFilter(lunchOnly = true)),
        BREAKFAST(RecipeFilter(meals = setOf(MealType.BREAKFAST))),
        SWEET(RecipeFilter(meals = setOf(MealType.SWEET))),
        DRINKS(RecipeFilter(meals = setOf(MealType.DRINK))),
        BASICS(RecipeFilter(meals = setOf(MealType.BASICS))),
    }

    const val PER_CATEGORY = 3

    /**
     * The free recipes in each category, as recipe ids. [ranked] is the kitchen's matches, best first,
     * without "quick" or "use this up", so that those filters can't swap in other recipes.
     */
    fun picks(ranked: List<RecipeMatch>): Map<Category, List<String>> {
        val taken = HashSet<String>()
        return Category.entries.associateWith { category ->
            val fitting = ranked.asSequence().filter { category.filter.accepts(it.recipe) && it.recipe.id !in taken }
            // A side dish only counts when there aren't enough real meals.
            val meals = fitting.filter { it.recipe.meal != MealType.SIDE }.take(PER_CATEGORY).toList()
            val sides = fitting.filter { it.recipe.meal == MealType.SIDE }.take(PER_CATEGORY - meals.size)
            (meals + sides).map { it.recipe.id }.also { taken += it }
        }
    }

    /** Splits a list into what this user can see and how many more the unlock would show. */
    fun <T> limit(list: List<T>, free: Collection<String>, unlocked: Boolean, id: (T) -> String): Limited<T> {
        if (unlocked) return Limited(list, hiddenCount = 0)
        val visible = list.filter { id(it) in free }
        return Limited(visible, hiddenCount = list.size - visible.size)
    }

    data class Limited<T>(val visible: List<T>, val hiddenCount: Int)
}
