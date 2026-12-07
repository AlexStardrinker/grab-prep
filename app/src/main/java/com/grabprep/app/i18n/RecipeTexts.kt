package com.grabprep.app.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.grabprep.app.data.recipes.RecipeDetail
import com.grabprep.app.data.recipes.RecipeRows
import com.grabprep.matching.Recipe
import com.grabprep.matching.TextFold

/**
 * Recipe titles and texts in the app's language, where they have been translated
 * (assets/recipe-text/<lang>.db, built by tools/recipes/translations/texts.py). Anything not
 * translated yet stays in English. Matching, food pictures and timers keep using the English
 * recipe, so the translated text is only what people read.
 */
class RecipeTexts(
    /** The language code ("pt", "ja"), or null for English. */
    val language: String?,
    private val titles: Map<String, String>,
    private val texts: (String) -> Translated? = { null },
) {
    /** A translated recipe's ingredient lines and steps, stored like recipes.db. */
    data class Translated(val title: String, val ingredients: String?, val steps: String?)

    private val foldedTitles: Map<String, String> by lazy { titles.mapValues { TextFold.fold(it.value) } }

    fun title(recipe: Recipe): String = titles[recipe.id] ?: recipe.title

    /** True when every typed word is part of the recipe's translated title ("sopa batata"). */
    fun titleMatches(recipe: Recipe, query: String): Boolean {
        val title = foldedTitles[recipe.id] ?: return false
        val words = TextFold.fold(query).split(' ').filter { it.isNotEmpty() }
        return words.isNotEmpty() && words.all { it in title }
    }

    /** [english] with its title, ingredient lines and steps in this language where translated. */
    fun detail(english: RecipeDetail): RecipeDetail {
        if (language == null) return english
        val t = texts(english.id)
        val title = t?.title ?: titles[english.id] ?: return english
        val ingredients = t?.ingredients?.let(RecipeRows::parseIngredientLines)
            ?.takeIf { it.map { l -> l.isHeading } == english.ingredients.map { l -> l.isHeading } }
        val steps = t?.steps?.let(RecipeRows::parseSteps)?.takeIf { it.size == english.steps.size }
        return english.copy(
            title = title,
            ingredients = ingredients ?: english.ingredients,
            steps = steps ?: english.steps,
            englishTitle = english.title,
            englishIngredients = english.ingredients,
            englishSteps = english.steps,
            translated = ingredients != null && steps != null,
        )
    }

    companion object {
        const val FOLDER = "recipe-text"
        val English = RecipeTexts(null, emptyMap())
    }
}

val LocalRecipeTexts = staticCompositionLocalOf { RecipeTexts.English }
