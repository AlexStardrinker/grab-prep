package com.grabprep.matching

import org.junit.Assert.assertEquals
import org.junit.Test

class ShelvesTest {
    @Test
    fun putsFoodsWhereTheyLive() {
        assertEquals(Shelf.FRIDGE, Shelves.of("Eggs"))
        assertEquals(Shelf.FRIDGE, Shelves.of("spinach"))
        assertEquals(Shelf.FRIDGE, Shelves.of("bell pepper"))
        assertEquals(Shelf.FRIDGE, Shelves.of("chicken"))
        assertEquals(Shelf.CUPBOARD, Shelves.of("rice"))
        assertEquals(Shelf.CUPBOARD, Shelves.of("onion"))
        assertEquals(Shelf.CUPBOARD, Shelves.of("canned tomatoes"))
        assertEquals(Shelf.CUPBOARD, Shelves.of("soy sauce"))
        assertEquals(Shelf.SPICES, Shelves.of("paprika"))
        assertEquals(Shelf.SPICES, Shelves.of("bay leaf"))
    }

    @Test
    fun quickSetupFoodsAreUnique() {
        val all = Shelves.quickSetup.values.flatten()
        assertEquals(all.size, all.toSet().size)
    }
}

class AvoidTest {
    private fun r(id: String, vararg foods: String) = Recipe(id, id, foods.map { RecipeIngredient(it) })

    private val matcher = RecipeMatcher(
        listOf(
            r("toastie", "bread", "cheddar cheese", "butter"),
            r("satay", "chicken", "peanut butter", "soy sauce"),
            r("ratatouille", "eggplant", "tomatoes", "onion"),
            r("omelette", "eggs", "butter", "onion"),
        ),
    )
    private val pantry = listOf("bread", "butter", "onion", "chicken", "eggs", "tomatoes")

    private fun ids(vararg avoid: String) = matcher.rank(pantry, avoid = avoid.toList()).map { it.recipe.id }.toSet()

    @Test
    fun hidesRecipesWithAvoidedFoods() {
        assertEquals(setOf("satay", "ratatouille", "omelette"), ids("cheese"))
        assertEquals(setOf("toastie", "ratatouille", "omelette"), ids("peanuts"))
        assertEquals(setOf("toastie", "satay"), ids("onion"))
    }

    @Test
    fun wholeWordsAndCompoundsOnly() {
        assertEquals(setOf("toastie", "satay", "ratatouille"), ids("egg"))
        assertEquals(setOf("satay", "ratatouille"), ids("butter"))
    }
}
