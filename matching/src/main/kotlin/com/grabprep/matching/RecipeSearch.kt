package com.grabprep.matching

import java.text.Normalizer

/**
 * The recipe search box. Every word typed must start a word of the recipe's title or of one of
 * its foods, so "chick" finds "Chicken curry" and "curry chicken" finds it too, in any order.
 * Case and accents don't matter ("creme" finds "Crème brûlée").
 */
object RecipeSearch {
    fun words(query: String): List<String> = fold(query).split(' ').filter { it.isNotEmpty() }

    fun matches(recipe: Recipe, words: List<String>): Boolean {
        if (words.isEmpty()) return true
        val haystack = buildList {
            addAll(fold(recipe.title).split(' '))
            recipe.ingredients.forEach { addAll(fold(it.name).split(' ')) }
        }.filter { it.isNotEmpty() }
        return words.all { w -> haystack.any { it.startsWith(w) } }
    }

    /** Title hits first, so "pancakes" lists pancake recipes before ones that only use pancake mix. */
    fun titleHit(recipe: Recipe, words: List<String>): Boolean {
        val title = fold(recipe.title).split(' ')
        return words.all { w -> title.any { it.startsWith(w) } }
    }

    private fun fold(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
}
