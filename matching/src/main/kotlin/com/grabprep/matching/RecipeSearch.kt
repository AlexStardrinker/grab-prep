package com.grabprep.matching

import java.text.Normalizer

/**
 * The recipe search box. Every word typed must start a word of the recipe's title or of one of
 * its foods, so "chick" finds "Chicken curry" and "curry chicken" finds it too, in any order.
 * Case and accents don't matter ("creme" finds "Crème brûlée").
 */
object RecipeSearch {
    private val accents = Regex("\\p{Mn}+")
    private val separators = Regex("[^a-z0-9]+")

    fun words(query: String): List<String> = fold(query).split(' ').filter { it.isNotEmpty() }

    fun matches(recipe: Recipe, words: List<String>): Boolean {
        if (words.isEmpty()) return true
        return words.all { w -> recipe.searchWords.any { it.startsWith(w) } }
    }

    /** Title hits first, so "pancakes" lists pancake recipes before ones that only use pancake mix. */
    fun titleHit(recipe: Recipe, words: List<String>): Boolean =
        words.all { w -> recipe.titleWords.any { it.startsWith(w) } }

    private fun fold(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(accents, "")
            .replace(separators, " ")
            .trim()
}
