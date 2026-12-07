package com.grabprep.app.ui.recipes

import com.grabprep.app.R
import com.grabprep.app.data.recipes.RecipeRows
import com.grabprep.app.data.recipes.SampleRecipes
import com.grabprep.app.i18n.FoodNames
import com.grabprep.app.i18n.XmlTexts
import com.grabprep.matching.RecipeMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

private val en = XmlTexts("en")
private val english = FoodNames.English

class RecipeTextTest {
    private val matcher = RecipeMatcher(SampleRecipes.all)

    @Test
    fun sampleRecipeIdsAreUnique() {
        assertEquals(SampleRecipes.all.size, SampleRecipes.all.map { it.id }.toSet().size)
    }

    @Test
    fun describesWhatYouHaveAndWhatIsMissing() {
        val toastie = matcher.rank(listOf("bread", "cheese")).first { it.recipe.id == "grilled-cheese" }
        assertEquals("Uses bread, cheese", usesText(en, english, toastie))
        assertEquals("Needs butter", statusText(en, english, toastie))
    }

    @Test
    fun countsSeveralMissingFoods() {
        val pancakes = matcher.rank(listOf("eggs")).first { it.recipe.id == "pancakes" }
        assertEquals("Needs ${pancakes.missing.size} more", statusText(en, english, pancakes))
        assertTrue(pancakes.missing.size > 1)
    }

    @Test
    fun saysWhenNothingIsMissing() {
        val toastie = matcher.rank(listOf("bread", "cheese", "butter")).first { it.recipe.id == "grilled-cheese" }
        assertEquals("You have everything", statusText(en, english, toastie))
        assertTrue(toastie.readyToCook)
    }

    @Test
    fun durations() {
        assertEquals("25 min", RecipeRows.durationText(en, 25))
        assertEquals("2 h", RecipeRows.durationText(en, 120))
        assertEquals("1 h 15 min", RecipeRows.durationText(en, 75))
    }
}

class CookTonightTextTest {
    @Test
    fun summaryCounts() {
        assertEquals("dishes you can make now", cookableText(en, 24, MealChip.Dinner))
        assertEquals("dish you can make now", cookableText(en, 1, MealChip.Dinner))
        assertEquals("breakfasts you can make now", cookableText(en, 0, MealChip.Breakfast))
        assertEquals("lunches you can make now", cookableText(en, 5, MealChip.Lunch))
        assertEquals("From 17 foods in your kitchen", summaryDetail(en, 17, null))
        assertEquals("Using up spinach, from 1 food in your kitchen", summaryDetail(en, 1, "spinach"))
    }

    @Test
    fun emptyFilterExplainsWhy() {
        assertEquals("No sweets match your kitchen yet", noMatchesTitle(en, english, CookControls(meal = MealChip.Sweet)))
        assertEquals("No quick dishes match your kitchen yet", noMatchesTitle(en, english, CookControls(quick = true)))
        assertEquals("No dishes use up kale yet", noMatchesTitle(en, english, CookControls(useUp = "kale")))
    }

    @Test
    fun searchSaysHowManyMatch() {
        assertEquals("1 recipe matches \"lasagne\"", searchSummary(en, 1, "lasagne"))
        assertEquals("12 recipes match \"curry\"", searchSummary(en, 12, "curry"))
        assertEquals(R.plurals.hidden_recipes, CookControls(query = "curry").hiddenText)
        assertEquals(R.plurals.hidden_dinner, CookControls().hiddenText)
    }
}

class UnlockTextTest {
    @Test
    fun countsHiddenRecipes() {
        assertEquals("1 more recipe in the full app", hiddenRecipesText(en, 1))
        assertEquals("7 more recipes in the full app", hiddenRecipesText(en, 7))
        assertEquals("21 more dinners in the full app", hiddenRecipesText(en, 21, MealChip.Dinner.hidden))
    }

    @Test
    fun showsPriceWhenKnown() {
        assertEquals("Unlock all recipes", unlockButtonText(en, null))
        assertEquals("Unlock all recipes for €3.99", unlockButtonText(en, "€3.99"))
    }
}

/** The same text in Brazilian Portuguese, with food names translated. */
class PortugueseTextTest {
    private val pt = XmlTexts("pt")
    private val names = FoodNames.parse(File("src/main/assets/food-names.tsv").readText(), Locale.forLanguageTag("pt-BR"))
    private val matcher = RecipeMatcher(SampleRecipes.all)

    @Test
    fun foodNamesAreTranslatedInSentences() {
        val toastie = matcher.rank(listOf("bread", "cheese")).first { it.recipe.id == "grilled-cheese" }
        assertEquals("Usa pão, queijo", usesText(pt, names, toastie))
        assertEquals("Falta manteiga", statusText(pt, names, toastie))
        assertEquals("Nenhum prato aproveita couve ainda", noMatchesTitle(pt, names, CookControls(useUp = "kale")))
    }

    @Test
    fun countsInPortuguese() {
        assertEquals("pratos para fazer agora", cookableText(pt, 24, MealChip.Dinner))
        assertEquals("Mais 21 jantares no app completo", hiddenRecipesText(pt, 21, MealChip.Dinner.hidden))
        assertEquals("Mais 21 almoços no app completo", hiddenRecipesText(pt, 21, MealChip.Lunch.hidden))
        assertEquals("Desbloquear todas as receitas por R$ 19,90", unlockButtonText(pt, "R$ 19,90"))
        assertEquals("1 h 15 min", RecipeRows.durationText(pt, 75))
    }
}
