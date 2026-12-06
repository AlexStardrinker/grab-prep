package com.grabprep.matching

/**
 * Broad kinds of food. The app colours each recipe's "plate" by the groups of its ingredients,
 * and can sort the kitchen by them.
 */
enum class FoodGroup {
    GREENS, VEGETABLES, FRUIT, DAIRY, EGGS, MEAT, FISH, GRAINS, BEANS_NUTS, SPICES, SAUCES, SWEET, DRINKS, BASICS,
}

object FoodGroups {
    private val exact: Map<String, FoodGroup> = buildMap {
        fun put(group: FoodGroup, vararg names: String) = names.forEach { put(it, group) }
        put(FoodGroup.BASICS, "water", "salt", "pepper", "oil", "olive oil", "vegetable oil", "sesame oil", "coconut oil",
            "baking powder", "baking soda", "yeast", "cream of tartar", "gelatin", "cornstarch", "xanthan gum",
            "citric acid", "pectin", "vital wheat gluten", "msg", "food coloring", "liquid smoke", "suet", "lard",
            "sourdough starter", "meringue powder", "custard powder", "protein powder", "nutritional yeast")
        put(FoodGroup.DAIRY, "butter", "margarine", "ghee", "milk", "buttermilk", "cream", "sour cream", "whipped cream",
            "evaporated milk", "condensed milk", "milk powder", "yogurt", "greek yogurt", "paneer", "halloumi", "brie",
            "mascarpone", "ricotta", "feta", "parmesan", "mozzarella", "almond milk", "ice cream")
        put(FoodGroup.EGGS, "eggs", "egg")
        put(FoodGroup.BEANS_NUTS, "tofu", "lentils", "chickpeas", "beans", "edamame", "peanut butter", "almond butter",
            "tahini", "hummus", "flaxseed", "chia seeds", "hemp heart", "nuts")
        put(FoodGroup.FISH, "fish", "salmon", "tuna", "shrimp", "crab", "scallops", "shellfish", "anchovies", "nori",
            "fish stock", "fish sauce")
        put(FoodGroup.MEAT, "chicken", "turkey", "duck", "beef", "pork", "lamb", "bacon", "ham", "sausage", "venison",
            "rabbit", "chicken stock", "beef stock", "gravy")
        put(FoodGroup.GRAINS, "flour", "rice", "pasta", "spaghetti", "noodles", "couscous", "quinoa", "bulgur", "barley",
            "oats", "millet", "bread", "bread crumbs", "tortillas", "pita bread", "hamburger buns", "pie crust",
            "crackers", "tortilla chips", "cereal", "cornmeal", "croutons", "wonton wrappers", "wheat germ", "crepe",
            "popcorn", "corn")
        put(FoodGroup.GREENS, "spinach", "kale", "lettuce", "arugula", "cabbage", "bok choy", "broccoli", "brussels sprouts",
            "green beans", "peas", "asparagus", "cucumber", "zucchini", "avocado", "green onion", "leek", "okra",
            "edamame", "greens", "sprouts", "bean sprouts", "celery", "parsley", "cilantro", "basil", "mint", "dill",
            "chives", "tarragon", "chervil", "lemongrass", "curry leaves", "bay leaf", "thyme", "oregano", "rosemary",
            "sage", "marjoram", "pesto", "guacamole", "olives", "capers", "pickles", "jalapeno", "fennel", "artichoke",
            "hearts palm", "tomatillos", "lime")
        put(FoodGroup.SPICES, "chili flakes", "chili powder", "cayenne pepper", "paprika", "curry powder", "curry paste",
            "garam masala", "cumin", "cumin seeds", "coriander", "coriander seeds", "turmeric", "cinnamon", "nutmeg",
            "cloves", "allspice", "cardamom", "star anise", "fennel seeds", "caraway seeds", "celery seed", "fenugreek",
            "saffron", "ginger powder", "garlic powder", "onion powder", "italian seasoning", "cajun seasoning",
            "asafoetida", "sumac", "mustard seeds", "dry mustard", "ajwain", "amchur powder", "bouquet garni",
            "lavender", "poppy seeds", "sesame seeds")
        put(FoodGroup.SAUCES, "tomatoes", "cherry tomatoes", "canned tomatoes", "sun dried tomatoes", "tomato paste",
            "tomato sauce", "ketchup", "salsa", "bbq sauce", "hot sauce", "chili pepper", "bell pepper", "pimento",
            "soy sauce", "oyster sauce", "hoisin sauce", "teriyaki sauce", "worcestershire sauce", "steak sauce",
            "sweet sour sauce", "miso", "tamarind", "condensed soup", "chutney", "cranberry sauce", "radishes", "beets",
            "pomegranate", "red onion", "sauerkraut")
        put(FoodGroup.SWEET, "sugar", "brown sugar", "powdered sugar", "honey", "maple syrup", "corn syrup", "molasses",
            "agave syrup", "stevia", "chocolate", "chocolate chips", "cocoa powder", "cooking chocolate", "nutella",
            "jam", "lemon curd", "chocolate syrup", "marshmallows", "cake mix", "instant pudding", "cookies",
            "butterscotch chips", "almond paste", "candied ginger", "vanilla extract", "almond extract", "malt extract",
            "rose water")
        put(FoodGroup.DRINKS, "coffee", "tea", "wine", "sherry", "beer", "rum", "vodka", "tequila", "gin", "whiskey",
            "brandy", "liqueur", "champagne", "soda", "grenadine", "angostura bitters", "lemonade", "coconut water",
            "orange juice", "apple juice", "pineapple juice", "cranberry juice")
    }

    /** Group of one food name (canonical or close to it). Unknown foods count as vegetables. */
    fun of(food: String): FoodGroup {
        val name = food.trim().lowercase().removeSuffix("?")
        exact[name]?.let { return it }
        return when {
            name.endsWith("cheese") -> FoodGroup.DAIRY
            name.endsWith("flour") || name.endsWith("rice") || name.endsWith("noodles") -> FoodGroup.GRAINS
            name.endsWith("beans") || name.endsWith("seeds") || NUTS.any { name.endsWith(it) } -> FoodGroup.BEANS_NUTS
            name.endsWith("vinegar") || name.endsWith("sauce") || name.endsWith("dressing") || name == "mustard" ||
                name == "mayonnaise" || name == "horseradish" -> FoodGroup.SAUCES
            name.endsWith("stock") -> FoodGroup.MEAT
            name.endsWith("juice") -> FoodGroup.DRINKS
            name.startsWith("coconut") -> FoodGroup.FRUIT
            FRUIT.any { name.endsWith(it) } -> FoodGroup.FRUIT
            else -> FoodGroup.VEGETABLES
        }
    }

    /**
     * The groups a recipe's plate shows, most common first, at most [max]. Staples like salt, oil and
     * baking powder are left out because they say nothing about how a dish looks.
     */
    fun plate(foods: List<String>, max: Int = 5): List<FoodGroup> {
        val counts = LinkedHashMap<FoodGroup, Int>()
        for (food in foods) {
            val group = of(food)
            if (group == FoodGroup.BASICS) continue
            counts[group] = (counts[group] ?: 0) + 1
        }
        if (counts.isEmpty()) return listOf(FoodGroup.BASICS)
        return counts.entries.sortedByDescending { it.value }.take(max).map { it.key }
    }

    private val NUTS = listOf("walnuts", "pecans", "almonds", "peanuts", "cashews", "hazelnuts", "pistachios", "pine nuts", "macadamia nuts")
    private val FRUIT = listOf(
        "lemon", "orange", "apples", "applesauce", "bananas", "berries", "strawberries", "blueberries", "raspberries",
        "blackberries", "cranberries", "cherries", "raisins", "dates", "apricots", "fruit", "peaches", "pears", "plums",
        "mango", "pineapple", "grapes", "watermelon", "melon", "kiwi", "papaya", "figs", "grapefruit", "rhubarb",
        "plantain", "goji berries", "pumpkin", "sweet potato", "carrots",
    )
}
