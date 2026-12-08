package com.grabprep.matching

import java.util.concurrent.ConcurrentHashMap

/**
 * Turns an ingredient name into a comparison key, so "Tomatoes", "fresh tomato" and "tomato"
 * all match, and "scallions" matches "green onion".
 *
 * Steps: lowercase, drop punctuation and preparation words ("chopped", "fresh"), singularise the
 * last word, then map known aliases to one name.
 */
class IngredientNormalizer(
    private val aliases: Map<String, String> = DEFAULT_ALIASES,
) {
    // The same few thousand food names come up over and over, and working out a key is slow.
    private val keys = ConcurrentHashMap<String, String>()

    fun key(raw: String): String = keys[raw] ?: computeKey(raw).also { keys[raw] = it }

    private fun computeKey(raw: String): String {
        val words = raw.lowercase()
            .replace('-', ' ')
            .replace(NON_LETTERS, " ")
            .split(' ')
            .filter { it.isNotBlank() && it !in DESCRIPTORS }
        if (words.isEmpty()) return ""
        val singular = words.dropLast(1) + singularize(words.last())
        val joined = singular.joinToString(" ")
        return aliases[joined] ?: joined
    }

    companion object {
        /**
         * A normalizer that also knows the bundled recipe data's alias table (other name -> food
         * name used in recipes), on top of [DEFAULT_ALIASES]. An alias is skipped when it would
         * redirect a food that recipes use under its own name, so "cheese" never turns into
         * "cheddar cheese".
         */
        fun withAliasTable(aliasTable: Map<String, String>, recipeFoods: Collection<String>): IngredientNormalizer {
            val plain = IngredientNormalizer(aliases = emptyMap())
            val foodKeys = recipeFoods.map(plain::key).toHashSet()
            val merged = HashMap<String, String>()
            fun put(alias: String, target: String) {
                val from = plain.key(alias)
                val to = plain.key(target)
                if (from.isEmpty() || to.isEmpty() || from == to || from in foodKeys || from in merged) return
                merged[from] = to
            }
            aliasTable.forEach { (alias, target) -> put(alias, target) }
            DEFAULT_ALIASES.forEach { (alias, target) -> put(alias, target) }
            return IngredientNormalizer(merged)
        }

        private val NON_LETTERS = Regex("[^a-z ]")

        /** Words that describe preparation or size, not which food it is. */
        val DESCRIPTORS: Set<String> = setOf(
            "fresh", "chopped", "diced", "minced", "sliced", "grated", "shredded", "crushed",
            "peeled", "large", "small", "medium", "ripe", "finely", "roughly", "thinly",
            "whole", "raw", "organic", "of", "canned", "tinned",
        )

        /** Words that end in "s" but are not plurals. */
        private val NOT_PLURAL: Set<String> = setOf(
            "hummus", "couscous", "asparagus", "molasses", "swiss", "bass", "citrus", "grits",
            "brussels",
        )

        private val IRREGULAR: Map<String, String> = mapOf(
            "leaves" to "leaf",
            "loaves" to "loaf",
            "halves" to "half",
            "knives" to "knife",
            "radishes" to "radish",
        )

        internal fun singularize(word: String): String {
            IRREGULAR[word]?.let { return it }
            if (word in NOT_PLURAL || word.length <= 3) return word
            return when {
                word.endsWith("ies") -> word.dropLast(3) + "y"
                word.endsWith("oes") -> word.dropLast(2)
                word.endsWith("ches") || word.endsWith("shes") ||
                    word.endsWith("sses") || word.endsWith("xes") -> word.dropLast(2)
                word.endsWith("ss") || word.endsWith("us") || word.endsWith("is") -> word
                word.endsWith("s") -> word.dropLast(1)
                else -> word
            }
        }

        /** Different names for the same food, keyed by the singular form. */
        val DEFAULT_ALIASES: Map<String, String> = mapOf(
            "scallion" to "green onion",
            "spring onion" to "green onion",
            "courgette" to "zucchini",
            "aubergine" to "eggplant",
            "capsicum" to "bell pepper",
            "garbanzo bean" to "chickpea",
            "garbanzo" to "chickpea",
            "rocket" to "arugula",
            "coriander leaf" to "cilantro",
            "minced beef" to "ground beef",
            "beef mince" to "ground beef",
            "all purpose flour" to "flour",
            "plain flour" to "flour",
            "caster sugar" to "sugar",
            "granulated sugar" to "sugar",
            "white sugar" to "sugar",
            "maize" to "corn",
            "sweetcorn" to "corn",
            "prawn" to "shrimp",
        )
    }
}
