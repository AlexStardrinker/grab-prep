package com.grabprep.app.i18n

import com.grabprep.app.data.recipes.IngredientLine
import com.grabprep.app.data.recipes.RecipeDetail
import com.grabprep.matching.Recipe
import com.grabprep.matching.RecipeIngredient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeTextsTest {
    private val soup = RecipeDetail(
        id = "101",
        title = "Sweet Potato Soup",
        foods = listOf("sweet potato", "onion"),
        ingredients = listOf(
            IngredientLine("For the soup", isHeading = true),
            IngredientLine("3 sweet potatoes", isHeading = false),
            IngredientLine("1 onion", isHeading = false),
        ),
        steps = listOf("Chop the onion.", "Simmer for 10 minutes."),
    )
    private val soupRecipe = Recipe(id = "101", title = "Sweet Potato Soup", ingredients = listOf(RecipeIngredient("sweet potato")))

    private val whole = RecipeTexts.Translated(
        title = "Sopa de batata-doce",
        ingredients = "## Para a sopa\n3 batatas-doces\n1 cebola",
        steps = "Pique a cebola.\nCozinhe por 10 minutos.",
    )

    @Test
    fun wholeTranslationReplacesTextButKeepsEnglishForMatching() {
        val texts = RecipeTexts("pt", mapOf("101" to "Sopa de batata-doce")) { if (it == "101") whole else null }
        val shown = texts.detail(soup)
        assertEquals("Sopa de batata-doce", shown.title)
        assertEquals("Para a sopa", shown.ingredients[0].text)
        assertTrue(shown.ingredients[0].isHeading)
        assertEquals("Pique a cebola.", shown.steps[0])
        assertTrue(shown.translated)
        assertEquals(soup.steps, shown.englishSteps)
        assertEquals(soup.ingredients, shown.englishIngredients)
        assertEquals("Sweet Potato Soup", shown.englishTitle)
    }

    @Test
    fun titleOnlyKeepsEnglishTextAndSaysSo() {
        val texts = RecipeTexts("pt", mapOf("101" to "Sopa de batata-doce"))
        val shown = texts.detail(soup)
        assertEquals("Sopa de batata-doce", shown.title)
        assertEquals(soup.steps, shown.steps)
        assertFalse(shown.translated)
    }

    @Test
    fun translationThatDoesNotLineUpFallsBackToEnglish() {
        val broken = whole.copy(steps = "Pique a cebola e cozinhe.")
        val shown = RecipeTexts("pt", emptyMap()) { broken }.detail(soup)
        assertEquals(soup.steps, shown.steps)
        assertFalse(shown.translated)
    }

    @Test
    fun englishAndUntranslatedRecipesAreUnchanged() {
        assertEquals(soup, RecipeTexts.English.detail(soup))
        assertEquals(soup, RecipeTexts("pt", emptyMap()).detail(soup))
        assertEquals("Sweet Potato Soup", RecipeTexts("pt", emptyMap()).title(soupRecipe))
    }

    @Test
    fun searchFindsTranslatedTitlesIgnoringAccentsAndOrder() {
        val texts = RecipeTexts("pt", mapOf("101" to "Sopa de batata-doce"))
        assertTrue(texts.titleMatches(soupRecipe, "batata sopa"))
        assertTrue(texts.titleMatches(soupRecipe, "SOPA"))
        assertFalse(texts.titleMatches(soupRecipe, "frango"))
        val ja = RecipeTexts("ja", mapOf("101" to "さつまいものスープ"))
        assertTrue(ja.titleMatches(soupRecipe, "スープ"))
    }
}
