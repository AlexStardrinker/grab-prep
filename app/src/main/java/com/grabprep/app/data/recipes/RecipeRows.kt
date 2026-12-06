package com.grabprep.app.data.recipes

import com.grabprep.matching.RecipeIngredient

/**
 * How the bundled recipe database stores things (see tools/recipes/build.py). Kept free of
 * Android types so it can be unit-tested on the JVM.
 */
internal object RecipeRows {
    /** "25 min", "1 h 15 min", "about 8 h" style, for cards and the recipe page. */
    fun durationText(minutes: Int): String = when {
        minutes < 60 -> "$minutes min"
        minutes % 60 == 0 -> "${minutes / 60} h"
        else -> "${minutes / 60} h ${minutes % 60} min"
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

/** Where a recipe comes from, for the credit line every recipe page must show. */
data class RecipeSource(val id: String, val name: String, val licence: String, val licenceUrl: String)

/** Everything the recipe page shows. */
data class RecipeDetail(
    val id: String,
    val title: String,
    val author: String,
    val url: String,
    val source: RecipeSource,
    /** Simple food names ("eggs", "spinach"), for the plate and the "you have" list. */
    val foods: List<String>,
    /** About how long it takes, or null when the recipe doesn't say. */
    val minutes: Int? = null,
    val ingredients: List<IngredientLine>,
    val steps: List<String>,
)
