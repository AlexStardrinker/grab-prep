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
        assertEquals(DishKind.PIE, kind("Apple Pie", MealType.SWEET))
        assertEquals(DishKind.JAR, kind("Basil Pesto", MealType.BASICS))
        assertEquals(DishKind.DRINK, kind("Strawberry Watermelon Mint Smoothie", MealType.DRINK))
    }

    @Test
    fun sweetsGetTheirOwnVessels() {
        assertEquals(DishKind.COOKIES, kind("Chocolate Chip Cookies", MealType.SWEET))
        assertEquals(DishKind.CAKE, kind("Banana Cake With Caramel Icing", MealType.SWEET))
        assertEquals(DishKind.BARS, kind("Fudge Brownies", MealType.SWEET))
        assertEquals(DishKind.DONUT, kind("Buttermilk Doughnuts", MealType.SWEET))
        assertEquals(DishKind.CANDY, kind("Peanut Butter Balls", MealType.SWEET))
        assertEquals(DishKind.DESSERT, kind("Chocolate Mousse", MealType.SWEET))
        assertEquals(DishKind.DESSERT, kind("Ginger Ice Cream", MealType.SWEET))
        assertEquals(DishKind.BREAD, kind("Cinnamon Rolls", MealType.SWEET))
        assertEquals(DishKind.JAR, kind("Chocolate Cake Frosting", MealType.SWEET))
    }

    @Test
    fun savouryDishesGetTheirOwnVessels() {
        assertEquals(DishKind.PIZZA, kind("BBQ Chicken Pizza"))
        assertEquals(DishKind.SANDWICH, kind("Veggie Burgers"))
        assertEquals(DishKind.TACO, kind("Spicy Beef Burrito"))
        assertEquals(DishKind.SKEWER, kind("Asian Beef Kebabs"))
        assertEquals(DishKind.PIE, kind("Quiche Lorraine"))
        assertEquals(DishKind.BREAD, kind("Seven-Grain Bread"))
        assertEquals(DishKind.BAKE, kind("Baked Ziti"))
    }

    @Test
    fun theDishIsNamedBeforeWith() {
        assertEquals(DishKind.PLATE, kind("Salmon With Cilantro Pesto"))
        assertEquals(DishKind.NOODLES, kind("Spaghetti with Tuna Sauce"))
        assertEquals(DishKind.JAR, kind("Easy Pesto", MealType.BASICS))
    }

    @Test
    fun bakingFiledAsAMainIsDrawnAsBaking() {
        val cookies = listOf("butter", "sugar", "eggs", "flour", "vanilla extract")
        assertEquals(DishKind.COOKIES, DishPlanner.kindOf("Butter Cookies From Scratch", MealType.MAIN, cookies))
        assertEquals(DishKind.CUPCAKE, DishPlanner.kindOf("Grandma's Treat", MealType.MAIN, cookies))
        assertEquals(DishKind.BREAD, DishPlanner.kindOf("Basic Bagel", MealType.MAIN, listOf("water", "yeast", "flour", "salt")))
        assertEquals(DishKind.PLATE, DishPlanner.kindOf("Fried Chicken", MealType.MAIN, listOf("chicken", "flour", "eggs")))
    }

    @Test
    fun onlyBreadGetsTheBreadPicture() {
        val dough = listOf("flour", "milk", "eggs", "cheese", "butter")
        assertEquals(DishKind.PANCAKES, DishPlanner.kindOf("Crêpes II", MealType.MAIN, dough))
        assertEquals(DishKind.PANCAKES, DishPlanner.kindOf("Sour Cream Blintzes", MealType.MAIN, dough))
        assertEquals(DishKind.PLATE, DishPlanner.kindOf("Cheese Dumplings", MealType.MAIN, dough + "bread"))
        assertEquals(DishKind.PLATE, DishPlanner.kindOf("Cheese Puffs (Pão de Queijo)", MealType.MAIN, dough))
        assertEquals(DishKind.PLATE, DishPlanner.kindOf("Fried Cheese", MealType.MAIN, dough))
        assertEquals(DishKind.COOKIES, DishPlanner.kindOf("Cheese Strips - Crackers", MealType.MAIN, dough))
        assertEquals(DishKind.PIE, kind("Spinach Puff Pastry"))
        assertEquals(DishKind.CANDY, kind("Profiteroles", MealType.SWEET))
        assertEquals(DishKind.BARS, kind("Chocolate Eclairs", MealType.SWEET))
    }

    @Test
    fun similarRecipesGetDifferentDishware() {
        val wares = listOf("Chocolate Chip Cookies", "Best Chocolate Chip Cookies", "Chewy Chocolate Chip Cookies",
            "Chocolate Chip Cookies II", "Soft Chocolate Chip Cookies", "Easy Chocolate Chip Cookies")
            .map { DishPlanner.plan(it, MealType.SWEET, listOf("flour", "butter", "sugar", "chocolate chips")).ware }
        assertTrue(wares.toSet().size >= 3)
        assertTrue(wares.all { it in DishPlanner.WARE_COLOURS })
    }

    @Test
    fun dishwareNeverHidesTheDish() {
        val plan = DishPlanner.plan("Tomato Soup", MealType.MAIN, listOf("tomatoes", "onion", "salt"))
        val c = plan.colour!!
        fun ch(x: Int, s: Int) = (x shr s and 0xFF)
        val d = listOf(16, 8, 0).maxOf { kotlin.math.abs(ch(c, it) - ch(plan.ware, it)) }
        assertTrue(d > 90)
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
