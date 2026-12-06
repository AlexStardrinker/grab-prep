package com.grabprep.app.data.recipes

import com.grabprep.matching.Recipe
import com.grabprep.matching.RecipeIngredient

/**
 * A small hand-written recipe list so the app works end to end.
 * Placeholder: it gets replaced by the bundled offline dataset once that import exists.
 */
object SampleRecipes {
    private fun recipe(id: String, title: String, vararg ingredients: String, optional: List<String> = emptyList()) =
        Recipe(
            id = id,
            title = title,
            ingredients = ingredients.map { RecipeIngredient(it) } +
                optional.map { RecipeIngredient(it, optional = true) },
        )

    val all: List<Recipe> = listOf(
        recipe("omelette", "Cheese omelette", "eggs", "cheese", "butter", "salt", "pepper", optional = listOf("chives")),
        recipe("scrambled-eggs", "Scrambled eggs on toast", "eggs", "bread", "butter", "milk", "salt"),
        recipe("french-toast", "French toast", "bread", "eggs", "milk", "sugar", "butter", optional = listOf("cinnamon")),
        recipe("pancakes", "Pancakes", "flour", "eggs", "milk", "sugar", "butter", "baking powder", "salt"),
        recipe("fried-rice", "Egg fried rice", "rice", "eggs", "green onions", "soy sauce", "carrots", "peas", "oil"),
        recipe("tomato-pasta", "Garlic tomato pasta", "pasta", "tomatoes", "garlic", "olive oil", "salt", optional = listOf("basil", "parmesan")),
        recipe("aglio-olio", "Spaghetti with garlic and oil", "spaghetti", "garlic", "olive oil", "chili flakes", "salt", optional = listOf("parsley")),
        recipe("caprese", "Tomato mozzarella salad", "tomatoes", "mozzarella", "basil", "olive oil", "salt"),
        recipe("grilled-cheese", "Grilled cheese sandwich", "bread", "cheese", "butter"),
        recipe("quesadilla", "Chicken quesadilla", "tortillas", "chicken", "cheese", "bell pepper", "oil", optional = listOf("sour cream")),
        recipe("chicken-stir-fry", "Chicken vegetable stir fry", "chicken", "bell pepper", "broccoli", "soy sauce", "garlic", "ginger", "oil", "rice"),
        recipe("roast-chicken-potatoes", "Chicken and potato tray bake", "chicken", "potatoes", "onion", "garlic", "olive oil", "salt", "pepper", optional = listOf("rosemary")),
        recipe("potato-soup", "Potato and leek soup", "potatoes", "leeks", "onion", "vegetable stock", "butter", "salt", optional = listOf("cream")),
        recipe("tomato-soup", "Tomato soup", "canned tomatoes", "onion", "garlic", "vegetable stock", "olive oil", "salt", optional = listOf("cream")),
        recipe("lentil-curry", "Red lentil curry", "red lentils", "onion", "garlic", "ginger", "curry powder", "coconut milk", "canned tomatoes", "oil", "salt"),
        recipe("chickpea-curry", "Chickpea and spinach curry", "chickpeas", "spinach", "onion", "garlic", "curry powder", "canned tomatoes", "oil", "salt"),
        recipe("bolognese", "Spaghetti bolognese", "spaghetti", "ground beef", "onion", "garlic", "carrots", "canned tomatoes", "olive oil", "salt"),
        recipe("chili", "Beef chili", "ground beef", "kidney beans", "onion", "garlic", "canned tomatoes", "chili powder", "oil", "salt"),
        recipe("tacos", "Beef tacos", "tortillas", "ground beef", "onion", "lettuce", "tomatoes", "cheese", optional = listOf("sour cream")),
        recipe("tuna-pasta", "Tuna pasta bake", "pasta", "canned tuna", "sweetcorn", "cheese", "milk", "butter", "flour"),
        recipe("veg-frittata", "Vegetable frittata", "eggs", "potatoes", "onion", "spinach", "cheese", "olive oil", "salt"),
        recipe("greek-salad", "Greek salad", "cucumber", "tomatoes", "red onion", "feta", "olives", "olive oil"),
        recipe("banana-smoothie", "Banana oat smoothie", "bananas", "milk", "oats", optional = listOf("honey")),
        recipe("porridge", "Porridge with fruit", "oats", "milk", "salt", optional = listOf("bananas", "honey")),
        recipe("guacamole", "Guacamole", "avocados", "lime", "red onion", "tomatoes", "salt", optional = listOf("cilantro")),
        recipe("mushroom-risotto", "Mushroom risotto", "rice", "mushrooms", "onion", "garlic", "vegetable stock", "butter", "parmesan"),
    )
}
