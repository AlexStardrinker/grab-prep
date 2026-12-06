package com.grabprep.matching

/** A stand-in for a missing food. [youHaveIt] is true when it is in the user's kitchen. */
data class Swap(val food: String, val youHaveIt: Boolean)

/** A small built-in table of common kitchen swaps ("No lemon? Use lime or vinegar"). */
object Swaps {
    private val table: Map<String, List<String>> = mapOf(
        "lemon" to listOf("lime", "vinegar"),
        "lime" to listOf("lemon", "vinegar"),
        "lemon juice" to listOf("lime", "vinegar"),
        "lime juice" to listOf("lemon", "vinegar"),
        "buttermilk" to listOf("yogurt", "milk"),
        "sour cream" to listOf("greek yogurt", "yogurt", "cream"),
        "yogurt" to listOf("sour cream", "greek yogurt"),
        "greek yogurt" to listOf("yogurt", "sour cream"),
        "cream" to listOf("milk", "evaporated milk"),
        "milk" to listOf("almond milk", "cream"),
        "butter" to listOf("margarine", "oil", "ghee"),
        "margarine" to listOf("butter"),
        "parmesan" to listOf("cheese", "cheddar cheese"),
        "cheddar cheese" to listOf("cheese", "mozzarella"),
        "mozzarella" to listOf("cheese", "cheddar cheese"),
        "cheese" to listOf("cheddar cheese", "mozzarella", "parmesan"),
        "feta" to listOf("goat cheese", "cheese"),
        "ricotta" to listOf("cottage cheese", "cream cheese"),
        "spinach" to listOf("kale", "greens"),
        "kale" to listOf("spinach", "greens"),
        "lettuce" to listOf("spinach", "arugula"),
        "arugula" to listOf("spinach", "lettuce"),
        "green onion" to listOf("onion", "chives", "leek"),
        "shallots" to listOf("onion", "red onion"),
        "red onion" to listOf("onion"),
        "onion" to listOf("red onion", "shallots", "leek"),
        "leek" to listOf("onion"),
        "garlic" to listOf("garlic powder"),
        "basil" to listOf("parsley", "oregano"),
        "cilantro" to listOf("parsley"),
        "parsley" to listOf("cilantro", "basil"),
        "thyme" to listOf("oregano", "italian seasoning"),
        "oregano" to listOf("thyme", "italian seasoning"),
        "rosemary" to listOf("thyme"),
        "chicken stock" to listOf("vegetable stock", "beef stock"),
        "vegetable stock" to listOf("chicken stock"),
        "beef stock" to listOf("chicken stock", "vegetable stock"),
        "wine" to listOf("vegetable stock", "chicken stock"),
        "honey" to listOf("maple syrup", "sugar"),
        "maple syrup" to listOf("honey", "brown sugar"),
        "brown sugar" to listOf("sugar", "honey"),
        "powdered sugar" to listOf("sugar"),
        "bread crumbs" to listOf("crackers", "oats"),
        "rice" to listOf("quinoa", "couscous"),
        "quinoa" to listOf("rice", "couscous"),
        "couscous" to listOf("quinoa", "rice"),
        "pasta" to listOf("spaghetti", "noodles"),
        "spaghetti" to listOf("pasta", "noodles"),
        "noodles" to listOf("spaghetti", "pasta"),
        "tortillas" to listOf("pita bread"),
        "pita bread" to listOf("tortillas", "bread"),
        "chickpeas" to listOf("beans", "lentils"),
        "beans" to listOf("chickpeas", "lentils"),
        "lentils" to listOf("chickpeas", "beans"),
        "beef" to listOf("turkey", "pork"),
        "pork" to listOf("chicken", "turkey"),
        "chicken" to listOf("turkey", "tofu"),
        "turkey" to listOf("chicken"),
        "bacon" to listOf("ham", "sausage"),
        "ham" to listOf("bacon"),
        "shrimp" to listOf("fish", "chicken"),
        "salmon" to listOf("fish", "tuna"),
        "zucchini" to listOf("eggplant", "squash"),
        "eggplant" to listOf("zucchini", "mushrooms"),
        "mushrooms" to listOf("zucchini", "eggplant"),
        "bell pepper" to listOf("zucchini", "carrots"),
        "canned tomatoes" to listOf("tomatoes", "tomato sauce"),
        "tomatoes" to listOf("canned tomatoes", "cherry tomatoes"),
        "tomato sauce" to listOf("canned tomatoes", "tomato paste"),
        "tomato paste" to listOf("tomato sauce", "ketchup"),
        "vinegar" to listOf("lemon", "lime"),
        "balsamic vinegar" to listOf("vinegar"),
        "soy sauce" to listOf("worcestershire sauce", "salt"),
        "mayonnaise" to listOf("greek yogurt", "sour cream"),
        "cornstarch" to listOf("flour"),
        "self raising flour" to listOf("flour"),
        "chili flakes" to listOf("chili powder", "cayenne pepper", "hot sauce"),
        "chili powder" to listOf("chili flakes", "paprika"),
        "cayenne pepper" to listOf("chili flakes", "chili powder"),
        "paprika" to listOf("chili powder"),
        "ginger" to listOf("ginger powder"),
    )

    /**
     * The best swap for a missing food: one the user has if any, otherwise the first general one.
     * [normalizer] compares names the way the matcher does ("Eggs" = "egg").
     */
    fun suggest(missing: String, kitchen: Collection<String>, normalizer: IngredientNormalizer = IngredientNormalizer()): Swap? {
        val options = table[missing.trim().lowercase()] ?: return null
        val have = kitchen.map(normalizer::key).toSet()
        options.firstOrNull { normalizer.key(it) in have }?.let { return Swap(it, youHaveIt = true) }
        return Swap(options.first(), youHaveIt = false)
    }
}
