package com.grabprep.matching

/** The kinds of dish the app can draw. Each has its own vessel: a bowl, a plate, a glass, a jar... */
enum class DishKind {
    SOUP, CURRY, GRAIN, SALAD, PLATE, OMELETTE, NOODLES, PANCAKES, DRINK, CUPCAKE, BAKE, JAR,
    COOKIES, CAKE, BARS, DONUT, CANDY, PIE, DESSERT, BREAD, PIZZA, SANDWICH, TACO, SKEWER,
}

/**
 * How to draw one recipe: the kind of dish, the colour of what's in it (0xRRGGBB, or null for the
 * vessel's own colours), the foods shown on top in order, the main food of a plated dish, whether
 * a soup gets a swirl of cream, and the colour of the dishware (bowl, plate rim, case, lid), which
 * varies from recipe to recipe so that similar recipes don't all share one picture.
 */
data class DishPlan(
    val kind: DishKind,
    val colour: Int?,
    val toppings: List<String>,
    val hero: String? = null,
    val creamy: Boolean = false,
    val ware: Int = DishPlanner.WARE_COLOURS.first(),
)

/**
 * Turns any recipe into a [DishPlan] from its title, meal type and foods, so all recipes get a
 * picture without drawing each one. Pure and deterministic.
 */
object DishPlanner {
    fun plan(title: String, meal: MealType, foods: List<String>): DishPlan {
        val names = foods.map { it.trim().lowercase().removeSuffix("?") }.distinct()
        val kind = kindOf(title, meal, names)
        val creamy = names.any { it in CREAMY }
        val colour = colourOf(kind, names, creamy)
        val hero = when (kind) {
            DishKind.PLATE -> heroOf(names) ?: toppable(kind, names).firstOrNull()
            DishKind.GRAIN, DishKind.SANDWICH, DishKind.TACO -> heroOf(names)
            else -> null
        }
        var toppings = toppable(kind, names).filter { it != hero }.take(4)
        // Nothing to show: the everyday foods (garlic, onion, eggs, lemon) say a little about the dish.
        if (toppings.isEmpty() && kind != DishKind.PLATE) {
            toppings = names.filter { it in EVERYDAY && it in FoodLooks.toppings && (kind !in LIGHT_TOPPINGS || it == "lemon") }.take(2)
        }
        // A plate with nothing on it says nothing: fall back on the everyday foods (eggs, onion, lemon...).
        var plated = hero
        if (kind == DishKind.PLATE && plated == null && toppings.isEmpty()) {
            val everyday = names.filter { it in FoodLooks.toppings && FoodGroups.of(it) != FoodGroup.BASICS }
            plated = everyday.firstOrNull()
            toppings = everyday.drop(1).take(3)
        } else if (kind == DishKind.PLATE && toppings.isEmpty()) {
            toppings = names.filter { it in EVERYDAY && it != plated && it in FoodLooks.toppings }.take(3)
        }
        val swirl = kind == DishKind.SOUP && (creamy || "cream" in words(title))
        return DishPlan(kind, colour, toppings, plated, swirl, wareOf(title, colour))
    }

    fun kindOf(title: String, meal: MealType, foods: List<String> = emptyList()): DishKind {
        if (meal == MealType.DRINK) return DishKind.DRINK
        val baking = meal == MealType.MAIN && isBaking(foods)
        val sweet = meal == MealType.SWEET || meal == MealType.BREAKFAST || baking && foods.any { it in SWEETENERS }
        val sweetDish = if (sweet) sweetKind(title) else null
        // The dish is named before any "with" or "in": "Salmon With Cilantro Pesto" is salmon, not a jar of pesto.
        return byWords(words(head(title)), sweetDish, jar = true, basics = meal == MealType.BASICS)
            ?: byWords(words(title), sweetDish, jar = meal == MealType.BASICS, basics = meal == MealType.BASICS)
            ?: when {
                meal == MealType.SWEET -> DishKind.CUPCAKE
                // Savoury baking with no dish word (fritters, cheese puffs, fried cheese...) is rarely a loaf:
                // a plate of its foods says more than a bread picture.
                baking && sweet -> DishKind.CUPCAKE
                meal == MealType.BASICS -> DishKind.JAR
                else -> DishKind.PLATE
            }
    }

    private fun byWords(w: Set<String>, sweetDish: DishKind?, jar: Boolean, basics: Boolean): DishKind? {
        fun has(set: Set<String>) = w.any { it in set }
        return when {
            has(DRINK_WORDS) -> DishKind.DRINK
            has(SOUP_WORDS) -> DishKind.SOUP
            has(STEW_WORDS) -> DishKind.CURRY
            has(SALAD_WORDS) -> DishKind.SALAD
            sweetDish != null -> sweetDish
            jar && has(JAR_WORDS) -> DishKind.JAR
            has(PANCAKE_WORDS) -> DishKind.PANCAKES
            has(PIZZA_WORDS) -> DishKind.PIZZA
            has(SANDWICH_WORDS) -> DishKind.SANDWICH
            has(TACO_WORDS) -> DishKind.TACO
            has(SKEWER_WORDS) -> DishKind.SKEWER
            has(PIE_WORDS) -> DishKind.PIE
            has(BREAD_WORDS) -> DishKind.BREAD
            has(BAKE_WORDS) -> DishKind.BAKE
            has(NOODLE_WORDS) -> DishKind.NOODLES
            has(GRAIN_WORDS) -> DishKind.GRAIN
            // A pierogi filling or a fritter batter is still a jar.
            !basics && has(DUMPLING_WORDS) -> DishKind.PLATE
            !basics && has(CRACKER_WORDS) -> DishKind.COOKIES
            has(EGG_WORDS) -> DishKind.OMELETTE
            else -> null
        }
    }

    /** The part of a title before "with", "in", "served"...: where the dish itself is named. */
    internal fun head(title: String): String = plain(title).split(HEAD_END).first()

    /** Lower case without accents, so "Crêpes" and "Gougères" read as "crepes" and "gougeres". */
    internal fun plain(title: String): String =
        java.text.Normalizer.normalize(title.lowercase(), java.text.Normalizer.Form.NFD).replace(MARKS, "")

    private val MARKS = Regex("""\p{M}+""")

    private val HEAD_END = Regex("\\b(with|w/|in|on|served|topped)\\b")

    /**
     * The sweet dish a title names, from the last dish word before any "with": "Banana Cake With
     * Caramel Icing" is a cake, "Chocolate Cake Frosting" a jar, "Fudge Brownies" bars.
     */
    internal fun sweetKind(title: String): DishKind? {
        return head(title).split(Regex("[^a-z]+")).filter { it.isNotEmpty() }.reversed().firstNotNullOfOrNull { w ->
            fold(w).firstNotNullOfOrNull { SWEET_KINDS[it] ?: if (it in JAR_WORDS) DishKind.JAR else null }
        }
    }

    /** A "main" that is really baking: flour, no meat, fish or vegetables. Many cakes and breads are filed as mains. */
    private fun isBaking(names: List<String>): Boolean =
        names.any { it.endsWith("flour") || it == "cornmeal" } && names.none { food ->
            val g = FoodGroups.of(food)
            g == FoodGroup.MEAT || g == FoodGroup.FISH ||
                food !in NEUTRAL && food in FoodLooks.toppings && (g == FoodGroup.VEGETABLES || g == FoodGroup.GREENS || g == FoodGroup.SAUCES)
        }

    /** The dishware colour: one of [WARE_COLOURS] picked from the title, never one that hides the dish's own colour. */
    private fun wareOf(title: String, colour: Int?): Int {
        val start = Math.floorMod(title.trim().lowercase().hashCode(), WARE_COLOURS.size)
        return (0 until WARE_COLOURS.size).map { WARE_COLOURS[(start + it) % WARE_COLOURS.size] }
            .first { colour == null || distance(it, colour) > 90 }
    }

    private fun distance(a: Int, b: Int): Int {
        fun ch(x: Int, s: Int) = (x shr s and 0xFF)
        return maxOf(kotlin.math.abs(ch(a, 16) - ch(b, 16)), kotlin.math.abs(ch(a, 8) - ch(b, 8)), kotlin.math.abs(ch(a, 0) - ch(b, 0)))
    }

    /** Dishware colours: basil, tomato, saffron, plum, blue and rose. */
    val WARE_COLOURS = listOf(0x2F8A57, 0xE2442F, 0xF2B233, 0x7B4F8E, 0x3B7BB3, 0xE58FA6)

    /** Title words, lower case, with plain plurals folded ("pies" -> "pie", "dishes" -> "dish"). */
    internal fun words(title: String): Set<String> =
        plain(title).split(Regex("[^a-z]+")).filter { it.isNotEmpty() }.flatMap { fold(it) }.toSet()

    private fun fold(w: String): List<String> =
        listOf(w, w.removeSuffix("s"), w.removeSuffix("es")) + if (w.endsWith("ies")) listOf(w.dropLast(3) + "y") else emptyList()

    private fun colourOf(kind: DishKind, names: List<String>, creamy: Boolean): Int? {
        if (kind in NO_TINT) return null
        if (kind == DishKind.OMELETTE) return DEFAULT_COLOUR.getValue(kind)
        val pool = names.filter { it !in NEUTRAL && it in FoodLooks.colours }.filter { food ->
            val g = FoodGroups.of(food)
            g != FoodGroup.BASICS && (g != FoodGroup.SPICES || kind in SPICED)
        }
        fun sweetPick() = pool.firstOrNull { FoodGroups.of(it) in SWEET_COLOURS }?.let { FoodLooks.colours[it] }
        val base = when (kind) {
            DishKind.GRAIN -> names.firstOrNull { it in GRAIN_BASES }?.let { FoodLooks.colours[it] }
            in SWEET_TINTED -> sweetPick()
            // Pizza sauce is tomato unless the recipe says otherwise (pesto, cream...).
            DishKind.PIZZA -> pool.firstOrNull { it in PIZZA_SAUCES }?.let { FoodLooks.colours[it] }
            else -> null
        } ?: if (kind == DishKind.PIZZA) null else pool.take(6).maxByOrNull { saturation(FoodLooks.colours.getValue(it)) }?.let { FoodLooks.colours[it] }
            // A plain sauce, dough or rub takes the colour of its plainer foods (butter, flour, milk, mustard...).
            ?: if (kind == DishKind.JAR) names.firstOrNull { it in FoodLooks.colours && it !in PLAIN && FoodGroups.of(it) != FoodGroup.BASICS }?.let { FoodLooks.colours[it] } else null
        val c = base ?: DEFAULT_COLOUR.getValue(kind)
        return when {
            creamy && (kind == DishKind.SOUP || kind == DishKind.CURRY) -> mix(c, 0xFBF3E2, 0.3f)
            // Dough stays doughy: the food only tints it.
            base != null && kind in DOUGHY -> mix(c, DEFAULT_COLOUR.getValue(kind), 0.45f)
            else -> c
        }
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
    private val NO_TINT = setOf(DishKind.SALAD, DishKind.PLATE, DishKind.SANDWICH, DishKind.TACO, DishKind.SKEWER)
    private val LIGHT_TOPPINGS = setOf(
        DishKind.DRINK, DishKind.CUPCAKE, DishKind.PANCAKES, DishKind.COOKIES, DishKind.CAKE, DishKind.BARS,
        DishKind.DONUT, DishKind.CANDY, DishKind.PIE, DishKind.DESSERT,
    )
    private val SWEET_TINTED = setOf(
        DishKind.CUPCAKE, DishKind.PANCAKES, DishKind.DRINK, DishKind.COOKIES, DishKind.CAKE, DishKind.BARS,
        DishKind.DONUT, DishKind.CANDY, DishKind.PIE, DishKind.DESSERT, DishKind.BREAD,
    )
    private val SPICED = setOf(DishKind.CURRY, DishKind.SOUP, DishKind.COOKIES, DishKind.BREAD, DishKind.CAKE, DishKind.BARS)
    private val PLAIN = setOf("salt", "pepper", "water")
    private val EVERYDAY = setOf("garlic", "onion", "eggs", "lemon")
    private val DOUGHY = setOf(DishKind.COOKIES, DishKind.BREAD, DishKind.BARS)
    private val PIZZA_SAUCES = setOf("tomato sauce", "tomatoes", "canned tomatoes", "tomato paste", "pesto", "bbq sauce", "cream", "alfredo sauce")
    private val SWEETENERS = setOf(
        "sugar", "brown sugar", "powdered sugar", "honey", "maple syrup", "condensed milk", "molasses", "corn syrup",
        "chocolate", "chocolate chips", "cocoa powder", "cooking chocolate", "jam", "nutella", "cake mix", "marshmallows",
    )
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
        DishKind.COOKIES to 0xDDA867, DishKind.CAKE to 0xFBF3E2, DishKind.BARS to 0x6B3B2A, DishKind.DONUT to 0xF6C9D2,
        DishKind.CANDY to 0x6B3B2A, DishKind.PIE to 0xB8203A, DishKind.DESSERT to 0xF2C94C, DishKind.BREAD to 0xE3A857,
        DishKind.PIZZA to 0xC8361F, DishKind.SANDWICH to 0xF3EEE6, DishKind.TACO to 0xF3EEE6, DishKind.SKEWER to 0xF3EEE6,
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
    private val PANCAKE_WORDS = setOf("pancake", "waffle", "crepe", "hotcake", "blini", "bliny", "blintz", "blintze", "flapjack",
        "latke", "aebleskiver")
    /** Savoury dumplings and fried bites: drawn as a plate of their foods, not as bread. */
    private val DUMPLING_WORDS = setOf("dumpling", "pierogi", "pierogie", "perogie", "perogy", "pelmeni", "gyoza", "potsticker",
        "wonton", "dim", "fritter", "puff", "gougere", "croquette")
    private val CRACKER_WORDS = setOf("cracker", "wafer")
    private val BAKE_WORDS = setOf("lasagna", "lasagne", "bake", "baked", "gratin", "crumble", "cobbler", "meatloaf", "enchilada",
        "pudding", "souffle", "moussaka", "pot", "strata", "cannelloni", "manicotti", "ziti")
    private val PIE_WORDS = setOf("pie", "tart", "tartlet", "quiche", "galette", "strudel", "pasty", "pastie", "empanada", "turnover",
        "wellington", "tourtiere", "spanakopita", "samosa", "pastry", "pastrie", "pithivier")
    private val BREAD_WORDS = setOf("bread", "loaf", "bun", "bagel", "biscuit", "focaccia", "naan", "pretzel", "cornbread", "croissant",
        "scone", "muffin", "brioche", "baguette", "ciabatta", "crumpet", "bruschetta", "crostini", "toast", "breadstick", "challah",
        "roti", "chapati", "paratha", "puri", "sourdough", "popover", "knot", "pupusa", "arepa", "hush", "puppy", "puppie")
    private val PIZZA_WORDS = setOf("pizza", "flatbread", "calzone", "pizzette", "stromboli", "pissaladiere", "lahmacun")
    private val SANDWICH_WORDS = setOf("sandwich", "sandwiche", "burger", "hamburger", "cheeseburger", "slider", "panini", "sub", "hoagie",
        "melt", "sloppy", "toastie", "blt", "reuben", "po", "boy", "hero", "banh", "croque", "club", "dog", "hotdog")
    private val TACO_WORDS = setOf("taco", "burrito", "wrap", "quesadilla", "fajita", "tostada", "chimichanga", "gyro", "shawarma", "pita",
        "tortilla", "flauta", "taquito", "chalupa", "roll")
    private val SKEWER_WORDS = setOf("kebab", "kabob", "kebob", "skewer", "satay", "sate", "souvlaki", "yakitori", "brochette", "shashlik", "kabab")

    /** Words that name a sweet dish, and the vessel each is drawn in. */
    private val SWEET_KINDS: Map<String, DishKind> = buildMap {
        fun put(kind: DishKind, vararg ws: String) = ws.forEach { put(it, kind) }
        put(DishKind.PANCAKES, "pancake", "waffle", "crepe", "hotcake", "blini", "bliny", "blintz", "flapjack", "baghrir", "dutch", "baby")
        put(DishKind.DONUT, "donut", "doughnut", "cruller", "beignet", "churro", "fritter", "zeppole", "bunuelo", "malasada", "funnel",
            "sopapilla", "sufganiyot", "loukoumade", "wing", "koeksister", "oliebollen", "paczki")
        put(DishKind.COOKIES, "cookie", "biscuit", "shortbread", "snickerdoodle", "macaroon", "macaron", "biscotti", "gingersnap", "snap",
            "tuile", "wafer", "crinkle", "alfajore", "madeleine", "amaretti", "florentine", "pizzelle", "ladyfinger", "kiss", "thumbprint",
            "rugelach", "biscochito", "bizcochito", "meringue", "gingerbread", "speculoos", "kipferl", "polvorone", "cracker", "graham",
            "button", "pinwheel", "sandie", "jumble", "cooky", "lebkuchen", "pfeffernusse", "springerle", "cantuccini", "canestrelli", "canestreletti")
        put(DishKind.BARS, "brownie", "blondie", "bar", "square", "fudge", "slice", "baklava", "bark", "rocky", "road", "nanaimo", "eclair")
        put(DishKind.CANDY, "candy", "truffle", "bonbon", "praline", "toffee", "brittle", "caramel", "marshmallow", "lollipop", "ball",
            "bite", "drop", "divinity", "nougat", "marzipan", "buckeye", "cluster", "lolly", "delight", "gumdrop", "mint", "pop",
            "turtle", "haystack", "chew", "taffy", "profiterole", "puff", "halva", "halwa", "barfi", "burfi", "ladoo", "laddu", "brigadeiro", "date", "energy")
        put(DishKind.CAKE, "cake", "cheesecake", "torte", "gateau", "tiramisu", "pavlova", "roulade", "lamington", "bundt", "kuchen",
            "baba", "savarin", "charlotte", "sponge", "genoise", "dacquoise", "yum", "velvet", "tres", "leches", "angel")
        put(DishKind.CUPCAKE, "cupcake", "muffin", "scone", "popover", "friand", "cakelet")
        put(DishKind.PIE, "pie", "tart", "tartlet", "galette", "cobbler", "crumble", "strudel", "turnover", "crostata", "clafoutis",
            "clafouti", "pastry", "pastrie", "danish", "kolache", "kolacky", "pasty", "empanada", "betty", "buckle", "slump", "dumpling",
            "crisp", "pandowdy", "tarte", "tatin", "frangipane", "cannoli", "pithivier")
        put(DishKind.DESSERT, "pudding", "mousse", "parfait", "trifle", "custard", "sorbet", "gelato", "ice", "sundae", "fool", "posset",
            "brulee", "flan", "syllabub", "granita", "semifreddo", "sherbet", "sherbert", "cotta", "mess", "jello", "souffle", "dessert",
            "zabaglione", "creme", "cream", "kulfi", "affogato", "junket", "blancmange", "yogurt", "smoothie", "compote", "arequipe")
        put(DishKind.BREAD, "bread", "loaf", "bun", "roll", "bagel", "brioche", "baguette", "challah", "pretzel", "focaccia", "naan",
            "crumpet", "crescent", "ciabatta", "cornbread", "sourdough", "babka", "stollen", "panettone", "knot", "twist", "braid",
            "apart", "monkey", "sticky", "kringle", "pull", "zopf", "pulla", "teacake", "toast", "croissant")
        put(DishKind.BAKE, "bake", "casserole", "strata")
    }
    private val NOODLE_WORDS = setOf("pasta", "spaghetti", "noodle", "linguine", "fettuccine", "fettucine", "penne", "macaroni", "mac",
        "lo", "mein", "carbonara", "alfredo", "rigatoni", "fusilli", "tagliatelle", "ravioli", "tortellini", "gnocchi", "gnocci", "orzo", "udon", "soba", "pad")
    private val GRAIN_WORDS = setOf("rice", "risotto", "pilaf", "pilau", "paella", "oatmeal", "porridge", "quinoa", "couscous", "bowl",
        "granola", "biryani", "congee", "polenta", "grits", "bulgur", "muesli", "kedgeree")
    private val EGG_WORDS = setOf("omelet", "omelette", "frittata", "scrambled", "shakshuka", "egg")
}
