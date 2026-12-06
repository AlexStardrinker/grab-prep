package com.grabprep.matching

/** The kinds of dish the app can draw. Each has its own vessel: a bowl, a plate, a glass, a jar... */
enum class DishKind { SOUP, CURRY, GRAIN, SALAD, PLATE, OMELETTE, NOODLES, PANCAKES, DRINK, CUPCAKE, BAKE, JAR }

/**
 * How to draw one recipe: the kind of dish, the colour of what's in it (0xRRGGBB, or null for the
 * vessel's own colours), the foods shown on top in order, the main food of a plated dish, and whether
 * a soup gets a swirl of cream.
 */
data class DishPlan(
    val kind: DishKind,
    val colour: Int?,
    val toppings: List<String>,
    val hero: String? = null,
    val creamy: Boolean = false,
)

/**
 * Turns any recipe into a [DishPlan] from its title, meal type and foods, so all recipes get a
 * picture without drawing each one. Pure and deterministic.
 */
object DishPlanner {
    fun plan(title: String, meal: MealType, foods: List<String>): DishPlan {
        val names = foods.map { it.trim().lowercase().removeSuffix("?") }.distinct()
        val kind = kindOf(title, meal)
        val creamy = names.any { it in CREAMY }
        val colour = colourOf(kind, names, creamy)
        val hero = if (kind == DishKind.PLATE || kind == DishKind.GRAIN) heroOf(names) ?: if (kind == DishKind.PLATE) toppable(kind, names).firstOrNull() else null else null
        var toppings = toppable(kind, names).filter { it != hero }.take(4)
        // A plate with nothing on it says nothing: fall back on the everyday foods (eggs, onion, lemon...).
        var plated = hero
        if (kind == DishKind.PLATE && plated == null && toppings.isEmpty()) {
            val everyday = names.filter { it in FoodLooks.toppings && FoodGroups.of(it) != FoodGroup.BASICS }
            plated = everyday.firstOrNull()
            toppings = everyday.drop(1).take(3)
        }
        val swirl = kind == DishKind.SOUP && (creamy || "cream" in words(title))
        return DishPlan(kind, colour, toppings, plated, swirl)
    }

    fun kindOf(title: String, meal: MealType): DishKind {
        val w = words(title)
        fun has(set: Set<String>) = w.any { it in set }
        return when {
            meal == MealType.DRINK || has(DRINK_WORDS) -> DishKind.DRINK
            has(SOUP_WORDS) -> DishKind.SOUP
            has(STEW_WORDS) -> DishKind.CURRY
            has(SALAD_WORDS) -> DishKind.SALAD
            meal in SWEET_MEALS && has(PANCAKE_WORDS) -> DishKind.PANCAKES
            meal in SWEET_MEALS && has(SMALL_BAKE_WORDS) -> DishKind.CUPCAKE
            meal in SWEET_MEALS && has(BAKE_WORDS) -> DishKind.BAKE
            has(JAR_WORDS) -> DishKind.JAR
            has(PANCAKE_WORDS) -> DishKind.PANCAKES
            has(BAKE_WORDS) -> DishKind.BAKE
            has(NOODLE_WORDS) -> DishKind.NOODLES
            has(GRAIN_WORDS) -> DishKind.GRAIN
            has(EGG_WORDS) -> DishKind.OMELETTE
            meal == MealType.SWEET -> DishKind.CUPCAKE
            meal == MealType.BASICS -> DishKind.JAR
            else -> DishKind.PLATE
        }
    }

    /** Title words, lower case, with plain plurals folded ("pies" -> "pie", "dishes" -> "dish"). */
    internal fun words(title: String): Set<String> =
        title.lowercase().split(Regex("[^a-z]+")).filter { it.isNotEmpty() }.flatMap { w ->
            listOf(w, w.removeSuffix("s"), w.removeSuffix("es"))
        }.toSet()

    private fun colourOf(kind: DishKind, names: List<String>, creamy: Boolean): Int? {
        if (kind in NO_TINT) return null
        if (kind == DishKind.OMELETTE) return DEFAULT_COLOUR.getValue(kind)
        val pool = names.filter { it !in NEUTRAL && it in FoodLooks.colours }.filter { food ->
            val g = FoodGroups.of(food)
            g != FoodGroup.BASICS && (g != FoodGroup.SPICES || kind == DishKind.CURRY || kind == DishKind.SOUP)
        }
        val base = when (kind) {
            DishKind.GRAIN -> names.firstOrNull { it in GRAIN_BASES }?.let { FoodLooks.colours[it] }
            DishKind.CUPCAKE, DishKind.PANCAKES, DishKind.DRINK -> pool.firstOrNull { FoodGroups.of(it) in SWEET_COLOURS }?.let { FoodLooks.colours[it] }
            else -> null
        } ?: pool.take(6).maxByOrNull { saturation(FoodLooks.colours.getValue(it)) }?.let { FoodLooks.colours[it] }
        val c = base ?: DEFAULT_COLOUR.getValue(kind)
        return if (creamy && (kind == DishKind.SOUP || kind == DishKind.CURRY)) mix(c, 0xFBF3E2, 0.3f) else c
    }

    private fun heroOf(names: List<String>): String? = names.firstOrNull { food ->
        food in FoodLooks.toppings && (FoodGroups.of(food) in HERO_GROUPS || food == "tofu")
    }

    private fun toppable(kind: DishKind, names: List<String>): List<String> = names.filter { food ->
        food in FoodLooks.toppings && food !in NEUTRAL && FoodGroups.of(food).let { g ->
            g != FoodGroup.BASICS && g != FoodGroup.SPICES &&
                (kind !in LIGHT_TOPPINGS || g in SWEET_COLOURS || g == FoodGroup.GREENS && food in GARNISH_HERBS)
        }
    }

    internal fun saturation(rgb: Int): Float {
        val r = (rgb shr 16 and 0xFF) / 255f
        val g = (rgb shr 8 and 0xFF) / 255f
        val b = (rgb and 0xFF) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        return if (max == 0f) 0f else (max - min) / max
    }

    internal fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(x: Int, s: Int) = (x shr s and 0xFF)
        fun m(s: Int) = (ch(a, s) + (ch(b, s) - ch(a, s)) * t).toInt().coerceIn(0, 255)
        return (m(16) shl 16) or (m(8) shl 8) or m(0)
    }

    private val SWEET_MEALS = setOf(MealType.SWEET, MealType.BREAKFAST)
    private val NO_TINT = setOf(DishKind.SALAD, DishKind.PLATE)
    private val LIGHT_TOPPINGS = setOf(DishKind.DRINK, DishKind.CUPCAKE, DishKind.PANCAKES)
    private val SWEET_COLOURS = setOf(FoodGroup.FRUIT, FoodGroup.SWEET, FoodGroup.BEANS_NUTS)
    private val HERO_GROUPS = setOf(FoodGroup.MEAT, FoodGroup.FISH, FoodGroup.EGGS)
    private val GARNISH_HERBS = setOf("mint", "basil", "rosemary", "lavender")
    private val CREAMY = setOf("cream", "milk", "coconut milk", "coconut cream", "sour cream", "yogurt", "evaporated milk")
    private val GRAIN_BASES = setOf("rice", "brown rice", "wild rice", "arborio rice", "quinoa", "couscous", "bulgur", "barley", "millet", "oats", "lentils", "beans")

    /** Foods in nearly every recipe, which say nothing about how a dish looks. */
    private val NEUTRAL = setOf(
        "salt", "pepper", "water", "oil", "olive oil", "vegetable oil", "butter", "margarine", "flour", "sugar",
        "brown sugar", "powdered sugar", "baking powder", "baking soda", "yeast", "vanilla extract", "garlic", "onion",
        "eggs", "milk", "cornstarch", "lemon", "vinegar", "cream",
    )

    private val DEFAULT_COLOUR = mapOf(
        DishKind.SOUP to 0xE0A35A, DishKind.CURRY to 0xE8A33A, DishKind.GRAIN to 0xF3E3B8, DishKind.SALAD to 0x5FAE4A,
        DishKind.PLATE to 0xF3EEE6, DishKind.OMELETTE to 0xF4CF5A, DishKind.NOODLES to 0xC8361F, DishKind.PANCAKES to 0xC2741F,
        DishKind.DRINK to 0xF2B233, DishKind.CUPCAKE to 0xF6C9D2, DishKind.BAKE to 0xE3B26A, DishKind.JAR to 0xC8361F,
    )

    private val DRINK_WORDS = setOf("smoothie", "shake", "milkshake", "juice", "lemonade", "cocktail", "punch", "latte", "tea", "coffee",
        "margarita", "sangria", "mojito", "martini", "daiquiri", "drink", "cider", "nog", "eggnog", "lassi", "spritzer", "chai", "cocoa")
    private val SOUP_WORDS = setOf("soup", "chowder", "bisque", "broth", "gazpacho", "consomme", "minestrone", "pho", "ramen", "borscht")
    private val STEW_WORDS = setOf("curry", "stew", "chili", "chilli", "dal", "dhal", "daal", "goulash", "tagine", "korma", "masala",
        "gumbo", "jambalaya", "ragout", "casserole", "vindaloo", "chana", "stroganoff")
    private val SALAD_WORDS = setOf("salad", "slaw", "coleslaw", "tabbouleh", "tabouli")
    private val JAR_WORDS = setOf("sauce", "dressing", "dip", "salsa", "jam", "jelly", "marinade", "pesto", "vinaigrette", "chutney",
        "relish", "syrup", "seasoning", "rub", "dough", "crust", "icing", "frosting", "gravy", "spread", "glaze", "pickle", "pickled",
        "hummus", "guacamole", "aioli", "mayonnaise", "ketchup", "mustard", "preserve", "marmalade", "stock", "curd", "compote")
    private val PANCAKE_WORDS = setOf("pancake", "waffle", "crepe", "hotcake", "blini", "flapjack")
    private val SMALL_BAKE_WORDS = setOf("cupcake", "muffin", "cookie", "brownie", "truffle", "macaroon", "macaron", "scone", "donut",
        "doughnut", "fudge", "cake", "cheesecake", "biscuit", "bar", "candy", "candie", "meringue", "blondie", "shortbread", "biscotti", "bonbon", "praline")
    private val BAKE_WORDS = setOf("pie", "tart", "lasagna", "lasagne", "bake", "baked", "gratin", "quiche", "crumble", "cobbler", "pizza",
        "bread", "loaf", "meatloaf", "enchilada", "pudding", "strudel", "galette", "focaccia", "flatbread", "souffle", "moussaka", "pot")
    private val NOODLE_WORDS = setOf("pasta", "spaghetti", "noodle", "linguine", "fettuccine", "fettucine", "penne", "macaroni", "mac",
        "lo", "mein", "carbonara", "alfredo", "rigatoni", "fusilli", "tagliatelle", "ravioli", "tortellini", "gnocchi", "orzo", "udon", "soba", "pad")
    private val GRAIN_WORDS = setOf("rice", "risotto", "pilaf", "pilau", "paella", "oatmeal", "porridge", "quinoa", "couscous", "bowl",
        "granola", "biryani", "congee", "polenta", "grits", "bulgur", "muesli", "kedgeree")
    private val EGG_WORDS = setOf("omelet", "omelette", "frittata", "scrambled", "shakshuka", "egg")
}
