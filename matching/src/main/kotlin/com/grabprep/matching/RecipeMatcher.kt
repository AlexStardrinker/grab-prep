package com.grabprep.matching

/**
 * Ranks recipes against the food a user has.
 *
 * Order (decided with the product owner):
 * 1. Ready to cook first: recipes missing at most [MatchOptions.readyToCookMaxMissing]
 *    ingredients, fewest missing first.
 * 2. Then, within each group, recipes that use more of the user's food.
 * 3. Ties: higher share of the recipe covered, then fewer missing, then title.
 *
 * Build one matcher per recipe list and reuse it: recipes are normalised once up front.
 */
class RecipeMatcher(
    recipes: List<Recipe>,
    private val normalizer: IngredientNormalizer = IngredientNormalizer(),
    staples: Set<String> = DEFAULT_STAPLES,
    compoundFoods: Set<String> = DEFAULT_COMPOUND_FOODS,
) {
    private val stapleKeys: Set<String> = staples.map(normalizer::key).toSet()
    private val compoundKeys: Set<String> = compoundFoods.map(normalizer::key).toSet()

    private class PreparedIngredient(val name: String, val key: String, val optional: Boolean)
    private class PreparedRecipe(val recipe: Recipe, val ingredients: List<PreparedIngredient>)

    private val prepared: List<PreparedRecipe> = recipes.map { recipe ->
        val seen = HashSet<String>()
        val ingredients = recipe.ingredients.mapNotNull { ingredient ->
            val key = normalizer.key(ingredient.name)
            if (key.isEmpty() || !seen.add(key)) null
            else PreparedIngredient(ingredient.name, key, ingredient.optional)
        }
        PreparedRecipe(recipe, ingredients)
    }

    /**
     * @param useUp a food the user wants to use up ("use this up"): only recipes that use it are returned.
     * @param avoid foods the user never wants ("foods I avoid"): recipes using any of them, even as a
     *   garnish, are left out. Avoiding "cheese" also hides "cheddar cheese"; avoiding "peanuts" hides
     *   "peanut butter"; avoiding "butter" does not hide "peanut butter".
     */
    fun rank(
        pantry: Collection<String>,
        options: MatchOptions = MatchOptions(),
        useUp: String? = null,
        avoid: Collection<String> = emptyList(),
    ): List<RecipeMatch> {
        val have = coveredKeys(pantry)
        val mustUse = useUp?.let { coveredKeys(listOf(it)) }
        val avoidKeys = avoid.map(normalizer::key).filter { it.isNotEmpty() }
        return prepared
            .filter { recipe -> mustUse == null || recipe.ingredients.any { it.key in mustUse } }
            .filter { recipe -> avoidKeys.isEmpty() || recipe.ingredients.none { avoids(it.key, avoidKeys) } }
            .map { match(it, have, options) }
            .filter { !options.hideRecipesUsingNothing || it.usedCount > 0 }
            .sortedWith(RANKING)
    }

    /** The normaliser this matcher uses, so callers can compare food names the same way. */
    val foodNormalizer: IngredientNormalizer get() = normalizer

    /**
     * Every recipe ingredient key the pantry satisfies. A specific food also covers the general
     * one it ends with ("cheddar cheese" covers "cheese", "brown rice" covers "rice"), except for
     * foods that are a different thing ("peanut butter" does not cover "butter").
     */
    private fun coveredKeys(pantry: Collection<String>): Set<String> {
        val covered = HashSet<String>()
        for (raw in pantry) {
            val key = normalizer.key(raw)
            if (key.isEmpty()) continue
            covered += key
            val words = key.split(' ')
            for (start in 1 until words.size) {
                // Stop once dropping more words would turn a compound food into its base food.
                if (words.subList(start - 1, words.size).joinToString(" ") in compoundKeys) break
                covered += words.subList(start, words.size).joinToString(" ")
            }
        }
        return covered
    }

    private val byId: Map<String, PreparedRecipe> by lazy { prepared.associateBy { it.recipe.id } }

    /** How one recipe lines up against the kitchen, for the recipe page. Null for an unknown id. */
    fun matchOne(recipeId: String, pantry: Collection<String>, options: MatchOptions = MatchOptions()): RecipeMatch? =
        byId[recipeId]?.let { match(it, coveredKeys(pantry), options) }

    private fun avoids(ingredientKey: String, avoidKeys: List<String>): Boolean = avoidKeys.any { avoided ->
        when {
            ingredientKey == avoided -> true
            // Whole words only: "egg" is not in "eggplant".
            !" $ingredientKey ".contains(" $avoided ") -> false
            // "peanut butter" is not butter, but it is peanuts.
            ingredientKey in compoundKeys && ingredientKey.endsWith(" $avoided") -> false
            else -> true
        }
    }

    private fun match(recipe: PreparedRecipe, have: Set<String>, options: MatchOptions): RecipeMatch {
        val used = ArrayList<String>()
        val missing = ArrayList<String>()
        val staples = ArrayList<String>()
        for (ingredient in recipe.ingredients) {
            when {
                ingredient.key in have -> used += ingredient.name
                options.assumeStaples && ingredient.key in stapleKeys -> staples += ingredient.name
                !ingredient.optional -> missing += ingredient.name
            }
        }
        return RecipeMatch(
            recipe = recipe.recipe,
            used = used,
            missing = missing,
            staples = staples,
            readyToCook = missing.size <= options.readyToCookMaxMissing,
        )
    }

    companion object {
        /** Assumed to be in every kitchen. Listed explicitly so "bell pepper" is not a staple. */
        val DEFAULT_STAPLES: Set<String> = setOf(
            "salt", "sea salt", "kosher salt", "table salt",
            "pepper", "black pepper", "ground black pepper", "ground pepper",
            "oil", "olive oil", "extra virgin olive oil", "vegetable oil", "cooking oil",
            "canola oil", "sunflower oil", "water",
        )

        /** Foods whose last word names a different food, so they must not stand in for it. */
        val DEFAULT_COMPOUND_FOODS: Set<String> = setOf(
            "peanut butter", "almond butter", "apple butter", "cocoa butter",
            "coconut milk", "almond milk", "soy milk", "oat milk", "rice milk", "coconut cream",
            "sweet potato", "green onion", "bell pepper", "chili pepper", "jalapeno pepper",
            "soy sauce", "fish sauce", "hot sauce", "ginger ale", "cream cheese",
            "rice vinegar", "corn starch", "baking powder",
            "garlic powder", "onion powder", "chicken stock", "beef stock", "vegetable stock",
            "chicken broth", "beef broth", "vegetable broth", "sour cream", "ice cream",
            "brown sugar", "powdered sugar", "icing sugar", "coconut oil", "sesame oil",
            "tomato paste", "tomato sauce", "lemon juice", "lime juice", "orange juice",
        )

        private val RANKING: Comparator<RecipeMatch> =
            compareByDescending<RecipeMatch> { it.readyToCook }
                .thenBy { if (it.readyToCook) it.missingCount else 0 }
                .thenByDescending { it.usedCount }
                .thenByDescending { it.coverage }
                .thenBy { it.missingCount }
                .thenBy { it.recipe.title.lowercase() }
    }
}
