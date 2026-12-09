package com.grabprep.matching

/** A recipe as the matcher sees it: a title and the names of the ingredients it needs. */
data class Recipe(
    val id: String,
    val title: String,
    val ingredients: List<RecipeIngredient>,
    val meal: MealType = MealType.MAIN,
    /** About how long it takes, or null when the recipe doesn't say. */
    val minutes: Int? = null,
    val stepCount: Int = 0,
    /** Also a good lunch (sandwiches, wraps, salads, soups...), whatever its meal type. */
    val lunch: Boolean = false,
) {
    // The words the search box looks through, worked out once: doing it for every recipe on
    // every search was slow.
    internal val titleWords: List<String> by lazy { RecipeSearch.words(title) }
    internal val searchWords: List<String> by lazy { titleWords + ingredients.flatMap { RecipeSearch.words(it.name) } }
}

/** What kind of dish a recipe is (worked out by tools/recipes/enrich.py). */
enum class MealType(val code: String) {
    MAIN("main"),
    SIDE("side"),
    BREAKFAST("breakfast"),
    SWEET("sweet"),
    DRINK("drink"),

    /** Sauces, dressings, dips, spice mixes, doughs: made to use in another dish. */
    BASICS("basics"),
    ;

    companion object {
        fun fromCode(code: String?): MealType = entries.firstOrNull { it.code == code } ?: MAIN
    }
}

/** Which recipes a list shows. The default is real food for tonight: no drinks, sweets or sauces. */
data class RecipeFilter(
    val meals: Set<MealType> = DINNER,
    /** Only recipes known to take at most this long. */
    val maxMinutes: Int? = null,
    /** Only recipes marked as a good lunch. */
    val lunchOnly: Boolean = false,
) {
    fun accepts(recipe: Recipe): Boolean =
        recipe.meal in meals && (!lunchOnly || recipe.lunch) &&
            (maxMinutes == null || (recipe.minutes != null && recipe.minutes <= maxMinutes))

    companion object {
        val DINNER: Set<MealType> = setOf(MealType.MAIN, MealType.SIDE)
    }
}

/**
 * One ingredient line of a recipe, already reduced to a food name ("onion", not "2 onions, diced").
 * Optional ingredients (garnishes, "to serve") never count as missing.
 */
data class RecipeIngredient(
    val name: String,
    val optional: Boolean = false,
)

/** How one recipe lines up against the food the user has. Names are as written in the recipe. */
data class RecipeMatch(
    val recipe: Recipe,
    /** Recipe ingredients the user has, not counting always-on-hand staples. */
    val used: List<String>,
    /** Required recipe ingredients the user does not have. */
    val missing: List<String>,
    /** Staples (salt, oil...) the recipe needs that are assumed to be on hand. */
    val staples: List<String>,
    /** True when the recipe is missing few enough ingredients to cook now. */
    val readyToCook: Boolean,
) {
    val usedCount: Int get() = used.size
    val missingCount: Int get() = missing.size

    /** Share of the recipe's required ingredients that the user has, staples included (0..1). */
    val coverage: Double
        get() {
            val have = used.size + staples.size
            val total = have + missing.size
            return if (total == 0) 0.0 else have.toDouble() / total
        }
}

data class MatchOptions(
    /** Treat salt, pepper, oil and water as always on hand. */
    val assumeStaples: Boolean = true,
    /** A recipe missing this many ingredients or fewer counts as ready to cook. */
    val readyToCookMaxMissing: Int = 1,
    /** Hide recipes that use none of the user's food. */
    val hideRecipesUsingNothing: Boolean = true,
)
