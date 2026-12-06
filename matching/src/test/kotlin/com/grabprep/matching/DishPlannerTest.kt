package com.grabprep.matching

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DishPlannerTest {
    private fun kind(title: String, meal: MealType = MealType.MAIN) = DishPlanner.kindOf(title, meal)

    @Test
    fun picksTheVesselFromTheTitle() {
        assertEquals(DishKind.SOUP, kind("Cream of Tomato Soup"))
        assertEquals(DishKind.CURRY, kind("Chicken Curry Without Coconut Milk"))
        assertEquals(DishKind.SALAD, kind("Greek Salad", MealType.SIDE))
        assertEquals(DishKind.GRAIN, kind("Char Siu Pork Fried Rice"))
        assertEquals(DishKind.NOODLES, kind("Simple Spaghetti"))
        assertEquals(DishKind.OMELETTE, kind("Spanish Omelet", MealType.BREAKFAST))
        assertEquals(DishKind.PANCAKES, kind("Yeast-Raised Pancakes", MealType.BREAKFAST))
        assertEquals(DishKind.CUPCAKE, kind("Strawberry Vanilla Cupcakes", MealType.SWEET))
        assertEquals(DishKind.BAKE, kind("Apple Pie", MealType.SWEET))
        assertEquals(DishKind.JAR, kind("Basil Pesto", MealType.BASICS))
        assertEquals(DishKind.DRINK, kind("Strawberry Watermelon Mint Smoothie", MealType.DRINK))
    }

    @Test
    fun savouryCakesAndButterChickenStayOnAPlate() {
        assertEquals(DishKind.PLATE, kind("Maryland Crab Cakes"))
        assertEquals(DishKind.PLATE, kind("Butter Chicken Thighs"))
    }

    @Test
    fun fallsBackOnTheMealType() {
        assertEquals(DishKind.PLATE, kind("Grilled Salmon With Lime Butter"))
        assertEquals(DishKind.CUPCAKE, kind("Grandma's Treat", MealType.SWEET))
        assertEquals(DishKind.JAR, kind("Herb Mix", MealType.BASICS))
    }

    @Test
    fun soupTakesTheColourOfItsMainFoodAndToppingsSkipStaples() {
        val plan = DishPlanner.plan("Cream of Tomato Soup", MealType.MAIN,
            listOf("tomatoes", "onion", "butter", "pepper", "garlic", "water", "cream", "salt", "mint"))
        assertEquals(DishKind.SOUP, plan.kind)
        assertTrue(plan.creamy)
        assertEquals(listOf("tomatoes", "mint"), plan.toppings)
        assertNotNull(plan.colour)
        val c = plan.colour!!
        assertTrue("tomato soup should be red, was ${c.toString(16)}", (c shr 16 and 0xFF) > (c and 0xFF))
    }

    @Test
    fun curryIsColouredByItsSpice() {
        val plan = DishPlanner.plan("Chicken Curry", MealType.MAIN,
            listOf("oil", "garlic", "ginger", "onion", "chicken", "evaporated milk", "curry powder"))
        assertNotNull(plan.colour)
        val c = plan.colour!!
        assertTrue(DishPlanner.saturation(c) > 0.3f)
        assertEquals("chicken", plan.toppings.first { it == "chicken" })
    }

    @Test
    fun platedDishPutsMeatOrFishInTheMiddle() {
        val plan = DishPlanner.plan("Grilled Salmon With Lime Butter", MealType.MAIN, listOf("butter", "lime", "salmon", "salt", "pepper"))
        assertEquals("salmon", plan.hero)
        assertEquals(listOf("lime"), plan.toppings)
        assertNull(plan.colour)
    }

    @Test
    fun drinksOnlyGetFruitAndHerbsOnTop() {
        val plan = DishPlanner.plan("Smoothie", MealType.DRINK, listOf("watermelon", "strawberries", "mint", "honey", "water"))
        assertEquals(listOf("watermelon", "strawberries", "mint"), plan.toppings)
    }

    @Test
    fun everyFoodWithALookHasAKnownGroupColour() {
        assertTrue(FoodLooks.colours.size >= 380)
        assertTrue(FoodLooks.toppings.containsAll(listOf("tomatoes", "chicken", "salmon", "basil")))
        assertTrue("soy sauce" !in FoodLooks.toppings)
    }
}
