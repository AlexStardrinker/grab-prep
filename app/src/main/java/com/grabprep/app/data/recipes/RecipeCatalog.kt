package com.grabprep.app.data.recipes

import com.grabprep.matching.IngredientNormalizer
import com.grabprep.matching.IngredientSearch
import com.grabprep.matching.Recipe
import com.grabprep.matching.RecipeMatcher
import com.grabprep.matching.StepFoods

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

    /** Finds which foods each recipe step mentions, for the small pictures under each step. */
    val stepFoods: StepFoods = StepFoods(aliases)

    /** For each step of [detail], the foods it mentions that have a picture, in the order they come up. */
    fun stepFoodsOf(detail: RecipeDetail, hasPicture: (String) -> Boolean): List<List<String>> =
        stepFoods.perStep(detail.steps, detail.foods, detail.ingredients.filterNot { it.isHeading }.map { it.text })
            .map { foods -> foods.filter(hasPicture) }
}
