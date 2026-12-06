package com.grabprep.matching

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
    fun key(raw: String): String {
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
        private val NON_LETTERS = Regex("[^a-z ]")

        /** Words that describe preparation or size, not which food it is. */
        val DESCRIPTORS: Set<String> = setOf(
            "fresh", "chopped", "diced", "minced", "sliced", "grated", "shredded", "crushed",
            "peeled", "large", "small", "medium", "ripe", "finely", "roughly", "thinly",
            "whole", "raw", "organic", "of",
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
            "chicken egg" to "egg",
            "maize" to "corn",
            "sweetcorn" to "corn",
            "prawn" to "shrimp",
        )
    }
}
