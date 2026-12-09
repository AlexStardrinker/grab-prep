package com.grabprep.app.data.recipes

import com.grabprep.app.i18n.FoodNames
import com.grabprep.matching.IngredientNormalizer
import com.grabprep.matching.IngredientSearch
import com.grabprep.matching.Recipe
import com.grabprep.matching.RecipeMatcher
import com.grabprep.matching.StepFoods

/** The loaded recipe list with the matcher and ingredient search built for it. */
class RecipeCatalog(
    val recipes: List<Recipe>,
    aliases: Map<String, String>,
    /** False while more recipes are still being read. */
    val complete: Boolean = true,
) {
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

    private var localSearch: Pair<String, IngredientSearch>? = null

    /** Type-ahead for [names]' language: English uses [search]; other languages match their own food names. */
    @Synchronized
    fun searchIn(names: FoodNames): IngredientSearch {
        val language = names.language ?: return search
        localSearch?.let { (lang, s) -> if (lang == language) return s }
        return IngredientSearch(recipes, normalizer, aliases = names.typeable, matchEnglishNames = false)
            .also { localSearch = language to it }
    }

    /** Finds which foods each recipe step mentions, for the small pictures under each step. */
    val stepFoods: StepFoods = StepFoods(aliases)

    /** For each step of [detail], the foods it mentions that have a picture, in the order they come up. */
    fun stepFoodsOf(detail: RecipeDetail, hasPicture: (String) -> Boolean): List<List<String>> =
        stepFoods.perStep(detail.englishSteps, detail.foods, detail.englishIngredients.filterNot { it.isHeading }.map { it.text })
            .map { foods -> foods.filter(hasPicture) }
}
