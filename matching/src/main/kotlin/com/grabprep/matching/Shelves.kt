package com.grabprep.matching

/** Where a food usually lives, for the fridge-door view of My kitchen. */
enum class Shelf(val label: String) {
    FRIDGE("Fridge"),
    CUPBOARD("Cupboard"),
    SPICES("Spices and herbs"),
}

object Shelves {
    private val cupboardVegetables = setOf(
        "onion", "onions", "red onion", "garlic", "potatoes", "potato", "sweet potato", "shallots", "shallot",
        "pumpkin", "squash", "butternut squash",
    )
    private val freshReds = setOf(
        "tomatoes", "tomato", "cherry tomatoes", "bell pepper", "chili pepper", "jalapeno", "radishes", "beets",
        "pomegranate", "pimento",
    )
    private val cupboardFruit = setOf(
        "raisins", "dates", "applesauce", "coconut", "dried cranberries", "dried apricots", "prunes", "figs",
        "goji berries", "dried fruit",
    )
    private val cupboardMeat = setOf("chicken stock", "beef stock", "gravy", "fish stock", "fish sauce", "anchovies", "nori", "tuna", "canned tuna")
    private val fridgeOther = setOf("tofu", "hummus", "edamame", "miso", "pesto", "salsa", "guacamole", "tortillas")
    private val dryHerbs = setOf("bay leaf", "curry leaves", "dried oregano", "dried thyme", "italian seasoning")

    fun of(food: String): Shelf {
        val name = food.trim().lowercase()
        if (name in dryHerbs || name.startsWith("dried ") && FoodGroups.of(name.removePrefix("dried ")) == FoodGroup.GREENS) {
            return Shelf.SPICES
        }
        if (name in fridgeOther) return Shelf.FRIDGE
        return when (FoodGroups.of(name)) {
            FoodGroup.SPICES -> Shelf.SPICES
            FoodGroup.DAIRY, FoodGroup.EGGS, FoodGroup.GREENS -> Shelf.FRIDGE
            FoodGroup.MEAT, FoodGroup.FISH -> if (name in cupboardMeat || name.startsWith("canned ")) Shelf.CUPBOARD else Shelf.FRIDGE
            FoodGroup.FRUIT -> if (name in cupboardFruit || name.startsWith("dried ") || name.startsWith("canned ")) Shelf.CUPBOARD else Shelf.FRIDGE
            FoodGroup.VEGETABLES -> if (name in cupboardVegetables || name.startsWith("canned ")) Shelf.CUPBOARD else Shelf.FRIDGE
            FoodGroup.SAUCES -> if (name in freshReds) Shelf.FRIDGE else Shelf.CUPBOARD
            else -> Shelf.CUPBOARD
        }
    }

    /** Common foods for first-launch quick setup, by shelf. All are names the recipes use. */
    val quickSetup: Map<Shelf, List<String>> = mapOf(
        Shelf.FRIDGE to listOf(
            "eggs", "milk", "butter", "cheese", "yogurt", "cream", "chicken", "beef", "bacon", "ham", "carrots",
            "bell pepper", "tomatoes", "spinach", "lettuce", "cucumber", "mushrooms", "broccoli", "zucchini", "lemon",
        ),
        Shelf.CUPBOARD to listOf(
            "rice", "pasta", "noodles", "flour", "bread", "oats", "onion", "garlic", "potatoes", "canned tomatoes",
            "beans", "chickpeas", "lentils", "tuna", "sugar", "honey", "soy sauce", "vinegar", "mustard", "peanut butter",
        ),
        Shelf.SPICES to listOf("paprika", "cumin", "chili flakes", "cinnamon", "oregano", "curry powder", "basil", "parsley", "thyme", "ginger"),
    )
}
