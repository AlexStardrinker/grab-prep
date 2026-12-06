package com.grabprep.app.data.recipes

import com.grabprep.matching.IngredientNormalizer
import com.grabprep.matching.IngredientSearch
import com.grabprep.matching.Recipe
import com.grabprep.matching.RecipeMatcher

/** The loaded recipe list with the matcher and ingredient search built for it. */
class RecipeCatalog(val recipes: List<Recipe>, aliases: Map<String, String>) {
    private val normalizer: IngredientNormalizer = IngredientNormalizer.withAliasTable(
        aliasTable = aliases,
        recipeFoods = recipes.flatMapTo(HashSet()) { r -> r.ingredients.map { it.name } },
    )
    val byId: Map<String, Recipe> by lazy { recipes.associateBy { it.id } }
    val matcher: RecipeMatcher = RecipeMatcher(recipes, normalizer)
    val search: IngredientSearch = IngredientSearch(
        recipes,
        normalizer,
        aliases = IngredientNormalizer.DEFAULT_ALIASES + aliases,
    )
}
