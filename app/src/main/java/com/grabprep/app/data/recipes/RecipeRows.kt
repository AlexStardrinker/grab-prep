package com.grabprep.app.data.recipes

import com.grabprep.app.R
import com.grabprep.app.i18n.Texts
import com.grabprep.matching.MealType
import com.grabprep.matching.RecipeIngredient

/**
 * How the bundled recipe database stores things (see tools/recipes/build.py). Kept free of
 * Android classes so it can be unit-tested on the JVM.
 */
internal object RecipeRows {
    /** "25 min", "1 h 15 min", "about 8 h" style, for cards and the recipe page. */
    fun durationText(t: Texts, minutes: Int): String = when {
        minutes < 60 -> t.get(R.string.duration_min, minutes)
        minutes % 60 == 0 -> t.get(R.string.duration_h, minutes / 60)
        else -> t.get(R.string.duration_h_min, minutes / 60, minutes % 60)
    }

    /** "eggs|salt?|chives?" -> eggs (required), salt and chives (optional). */
    fun parseFoods(foods: String): List<RecipeIngredient> =
        foods.split('|').filter { it.isNotBlank() }.map { food ->
            if (food.endsWith('?')) RecipeIngredient(food.dropLast(1), optional = true)
            else RecipeIngredient(food)
        }

    /** Ingredient lines as written; lines starting with "## " head a group ("For the sauce"). */
    fun parseIngredientLines(text: String): List<IngredientLine> =
        text.lines().filter { it.isNotBlank() }.map { line ->
            if (line.startsWith("## ")) IngredientLine(line.removePrefix("## ").trim(), isHeading = true)
            else IngredientLine(line.trim(), isHeading = false)
        }

    fun parseSteps(text: String): List<String> = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
}

data class IngredientLine(val text: String, val isHeading: Boolean)

/** Everything the recipe page shows. */
data class RecipeDetail(
    val id: String,
    val title: String,
    /** Simple food names ("eggs", "spinach"), for the picture and the food list. */
    val foods: List<String>,
    /** About how long it takes, or null when the recipe doesn't say. */
    val minutes: Int? = null,
    val meal: MealType = MealType.MAIN,
    val ingredients: List<IngredientLine>,
    val steps: List<String>,
    /** The English lines behind a translated recipe; matching, food pictures and timers read these. */
    val englishTitle: String = title,
    val englishIngredients: List<IngredientLine> = ingredients,
    val englishSteps: List<String> = steps,
    /** True when the ingredient lines and steps are in the app's language (not just the title). */
    val translated: Boolean = false,
    /** A sentence or two about the dish, or null when none has been written. */
    val description: String? = null,
)
