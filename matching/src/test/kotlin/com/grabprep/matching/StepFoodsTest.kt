package com.grabprep.matching

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.sql.DriverManager

class StepFoodsTest {
    private val aliases = mapOf(
        "scallion" to "green onion",
        "kahlua" to "liqueur",
        "espresso powder" to "coffee",
        "mozarella" to "cheese",
        "roasted red pepper" to "bell pepper",
        "red pepper flake" to "chili flakes",
        "vanilla" to "vanilla extract",
        "roll" to "hamburger buns",
        "chicken broth" to "chicken stock",
        "breast" to "chicken",
        "meat" to "beef",
    )
    private val stepFoods = StepFoods(aliases)

    private fun one(step: String, foods: List<String>, lines: List<String> = emptyList()): List<String> =
        stepFoods.perStep(listOf(step), foods, lines).single()

    @Test
    fun findsFoodsByNameAndPlural() {
        assertEquals(
            listOf("tomatoes", "onion", "garlic"),
            one("Dice the tomato and the onions, then add garlic.", listOf("garlic", "onion", "tomatoes", "salt")),
        )
    }

    @Test
    fun keepsOrderAndShowsEachFoodOnce() {
        assertEquals(listOf("butter", "sugar"), one("Melt butter. Add sugar and more butter.", listOf("sugar", "butter")))
    }

    @Test
    fun usesOtherNamesOnlyWhenTheIngredientListUsesThem() {
        val foods = listOf("green onion", "liqueur", "coffee")
        val lines = listOf("2 scallions, chopped", "2 tablespoons Kahlua", "1 tbsp espresso powder")
        assertEquals(
            listOf("coffee", "liqueur", "green onion"),
            one("Beat in the espresso powder, then the Kahlua. Top with scallions.", foods, lines),
        )
        // Same step, but the ingredient list never says "Kahlua": no guess.
        assertEquals(listOf("coffee"), one("Beat in the espresso powder, then the Kahlua.", foods, listOf("1 tbsp espresso powder")))
    }

    @Test
    fun longerNamesWin() {
        val foods = listOf("bell pepper", "chili flakes", "pepper", "salt")
        val lines = listOf("1 roasted red pepper", "1/2 teaspoon red pepper flakes", "black pepper")
        assertEquals(listOf("bell pepper"), one("Add the roasted red pepper.", foods, lines))
        assertEquals(listOf("chili flakes", "salt", "pepper"), one("Add red pepper flakes, salt and pepper.", foods, lines))
    }

    @Test
    fun lastWordStandsForTheFoodWhenItIsClear() {
        assertEquals(listOf("olive oil"), one("Heat the oil in a pan.", listOf("olive oil", "onion")))
        assertEquals(listOf("brown sugar"), one("Stir in the sugar.", listOf("brown sugar", "flour")))
        // Two foods end in "milk": don't pick one.
        assertEquals(emptyList<String>(), one("Pour in the milk.", listOf("condensed milk", "evaporated milk")))
        // "sauce" is too vague to mean soy sauce.
        assertEquals(emptyList<String>(), one("Pour the sauce over.", listOf("soy sauce", "rice")))
    }

    @Test
    fun skipsADifferentFoodThatStartsWithTheSameWord() {
        assertEquals(emptyList<String>(), one("Add the onion powder.", listOf("onion", "salt")))
        assertEquals(emptyList<String>(), one("Pour in the chicken stock.", listOf("chicken")))
        assertEquals(emptyList<String>(), one("Whisk in the coconut milk.", listOf("coconut", "sugar")))
        assertEquals(listOf("chicken stock"), one("Pour in the chicken broth.", listOf("chicken", "chicken stock"), listOf("2 cups chicken broth")))
    }

    @Test
    fun skipsVerbsThatLookLikeFoods() {
        assertEquals(listOf("butter", "sugar"), one("Cream the butter and sugar until fluffy.", listOf("cream", "butter", "sugar")))
        assertEquals(listOf("cream"), one("Stir in the cream.", listOf("cream", "butter")))
        assertEquals(emptyList<String>(), one("Roll out the dough.", listOf("hamburger buns"), listOf("4 rolls")))
    }

    @Test
    fun pluralPeppersMeansTheVegetableNotTheSpice() {
        assertEquals(listOf("bell pepper"), one("Slice the peppers.", listOf("bell pepper", "pepper", "salt")))
        assertEquals(listOf("salt", "pepper"), one("Season with salt and pepper.", listOf("bell pepper", "pepper", "salt")))
        assertEquals(emptyList<String>(), one("Slice the peppers.", listOf("bell pepper", "chili pepper", "pepper")))
    }

    @Test
    fun ignoresAccentsAndCase() {
        assertEquals(listOf("jalapeno"), one("Seed the JALAPEÑOS.", listOf("jalapeno")))
    }

    @Test
    fun aStepWithoutFoodsGetsNothing() {
        assertEquals(emptyList<String>(), one("Heat the oven to 180 C.", listOf("flour", "eggs")))
    }

    /** Runs over the whole bundled collection: prints how often steps get pictures, and a sample to read. */
    @Test
    fun wholeCollection() {
        val db = listOf(File("../app/src/main/assets/recipes.db"), File("app/src/main/assets/recipes.db")).first { it.exists() }
        DriverManager.getConnection("jdbc:sqlite:${db.absolutePath}").use { c ->
            val aliasTable = HashMap<String, String>()
            c.createStatement().executeQuery("SELECT alias, food FROM alias").use { rs ->
                while (rs.next()) aliasTable[rs.getString(1)] = rs.getString(2)
            }
            val finder = StepFoods(aliasTable)
            var steps = 0
            var withPictures = 0
            var pictures = 0
            val sample = ArrayList<String>()
            c.createStatement().executeQuery("SELECT id, foods, ingredients, steps FROM recipe ORDER BY id").use { rs ->
                while (rs.next()) {
                    val foods = rs.getString(2).split('|').filter { it.isNotBlank() }.map { it.removeSuffix("?") }
                    val lines = rs.getString(3).split('\n')
                    val recipeSteps = rs.getString(4).split('\n').filter { it.isNotBlank() }
                    val found = finder.perStep(recipeSteps, foods, lines)
                    found.forEach { f ->
                        assertTrue("only the recipe's own foods", foods.containsAll(f))
                        steps++
                        if (f.isNotEmpty()) withPictures++
                        pictures += f.size
                    }
                    if (rs.getLong(1) % 1500 == 0L) {
                        recipeSteps.zip(found).take(3).forEach { (s, f) -> sample += "  ${s.take(110)}\n    -> $f" }
                    }
                }
            }
            println("Step pictures: $withPictures of $steps steps show at least one food, $pictures pictures in all")
            sample.forEach(::println)
            assertTrue("most steps should find their foods", withPictures * 2 > steps)
        }
    }
}
