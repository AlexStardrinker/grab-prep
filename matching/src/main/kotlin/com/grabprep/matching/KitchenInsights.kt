package com.grabprep.matching

/** The one food that would open up the most dishes: "Buy eggs and you can make 31 more dishes." */
data class BuyOneThing(val food: String, val newDishes: Int)

/** Summaries the Cook tonight screen shows above the list. */
object KitchenInsights {
    /** Dishes needing nothing you don't have (staples aside). */
    fun cookableNow(matches: List<RecipeMatch>): Int = matches.count { it.missing.isEmpty() }

    /**
     * The missing food that most often is the *only* thing a recipe lacks, so buying it makes the most
     * recipes fully cookable. Null when no single food would open up at least [minDishes] dishes.
     * Foods count by their normalised key, so "egg" and "eggs" add up.
     */
    fun buyOneThing(
        matches: List<RecipeMatch>,
        normalizer: IngredientNormalizer = IngredientNormalizer(),
        minDishes: Int = 2,
    ): BuyOneThing? {
        val counts = HashMap<String, Int>()
        val spellings = HashMap<String, HashMap<String, Int>>()
        for (match in matches) {
            val food = match.missing.singleOrNull() ?: continue
            val key = normalizer.key(food)
            if (key.isEmpty()) continue
            counts[key] = (counts[key] ?: 0) + 1
            val forKey = spellings.getOrPut(key) { HashMap() }
            forKey[food] = (forKey[food] ?: 0) + 1
        }
        val best = counts.entries.maxWithOrNull(compareBy<Map.Entry<String, Int>> { it.value }.thenByDescending { it.key })
            ?: return null
        if (best.value < minDishes) return null
        // Name it the way most recipes write it.
        val name = spellings.getValue(best.key).entries.maxWith(compareBy<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).key
        return BuyOneThing(name, best.value)
    }
}
