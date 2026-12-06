package com.grabprep.app.data.recipes

import com.grabprep.matching.Recipe
import com.grabprep.matching.RecipeIngredient
import org.junit.Assert.assertEquals
import org.junit.Test

class RecipeRowsTest {
    @Test fun foodsWithQuestionMarkAreOptional() {
        assertEquals(
            listOf(RecipeIngredient("eggs"), RecipeIngredient("salt", optional = true), RecipeIngredient("green onion")),
            RecipeRows.parseFoods("eggs|salt?|green onion"),
        )
    }

    @Test fun ingredientGroupsBecomeHeadings() {
        assertEquals(
            listOf(IngredientLine("For the sauce", true), IngredientLine("2 tomatoes", false)),
            RecipeRows.parseIngredientLines("## For the sauce\n2 tomatoes\n"),
        )
    }

    @Test fun stepsSkipBlankLines() {
        assertEquals(listOf("Boil water.", "Add pasta."), RecipeRows.parseSteps("Boil water.\n\n Add pasta. "))
    }

    @Test fun catalogMatchesThroughBundledAliases() {
        val catalog = RecipeCatalog(
            recipes = listOf(Recipe("1", "Omelette", RecipeRows.parseFoods("eggs|green onion|salt"))),
            aliases = mapOf("scallion" to "green onion", "egg yolk" to "eggs"),
        )
        val match = catalog.matcher.rank(listOf("Scallions", "egg yolks")).single()
        assertEquals(listOf("eggs", "green onion"), match.used.sorted())
        assertEquals(emptyList<String>(), match.missing)
    }
}
