package com.grabprep.matching

import java.text.Normalizer

/**
 * Finds which of a recipe's foods each step mentions, so the step can show their pictures.
 *
 * Only the recipe's own foods are looked for, under these names:
 * - the food's own name ("tomatoes" also matches "tomato");
 * - other names for it from the alias table, but only ones the recipe's ingredient list uses, so
 *   "Kahlua" finds liqueur and "scallions" finds green onion in that recipe and nowhere else;
 * - the last word of a two-word food ("oil" for olive oil), when only one of the recipe's foods ends
 *   in it and that word is specific enough (not "sauce", "powder", "pepper"...).
 *
 * When in doubt it shows nothing: a food followed by a word that makes it a different food
 * ("onion powder", "chicken stock") is skipped, as are verbs that look like foods ("cream the butter",
 * "roll out") and "peppers" when it can't tell which pepper.
 */
class StepFoods(aliasTable: Map<String, String>) {
    /** Food name -> alias keys (each word singular), from the bundled alias table. */
    private val aliasesByFood: Map<String, List<String>> = aliasTable.entries
        .groupBy({ it.value }, { phraseKey(it.key) })

    /** For each step, the foods it mentions, in the order they first appear. */
    fun perStep(steps: List<String>, foods: List<String>, ingredientLines: List<String>): List<List<String>> {
        if (foods.isEmpty()) return steps.map { emptyList() }
        val names = namesFor(foods, ingredientLines)
        return steps.map { find(it, names) }
    }

    private class Names(
        val full: Map<String, String>,
        val heads: Map<String, String>,
        val hasVegetablePepper: Boolean,
        val pluralPepper: String?,
    ) {
        val longest: Int = full.keys.maxOfOrNull { it.count { c -> c == ' ' } + 1 } ?: 1
    }

    private fun namesFor(foods: List<String>, ingredientLines: List<String>): Names {
        val full = LinkedHashMap<String, String>()
        foods.forEach { food -> full.putIfAbsent(phraseKey(food), food) }
        val lineText = ingredientLines.joinToString(" | ", prefix = " ", postfix = " ") { line ->
            chunks(line).joinToString(" | ") { chunk -> chunk.joinToString(" ") { it.singular } }
        }
        foods.forEach { food ->
            aliasesByFood[food].orEmpty().forEach { alias ->
                if (alias.isNotEmpty() && alias !in full && lineText.contains(" $alias ")) full[alias] = food
            }
        }
        val headClaims = HashMap<String, MutableSet<String>>()
        foods.forEach { food ->
            val words = phraseKey(food).split(' ')
            if (words.size >= 2) headClaims.getOrPut(words.last()) { LinkedHashSet() } += food
        }
        val heads = headClaims
            .filter { (head, claimants) -> claimants.size == 1 && head !in BAD_HEADS && head !in full }
            .mapValues { it.value.first() }
        val peppers = foods.filter { it != "pepper" && (it.endsWith(" pepper") || it == "jalapeno") }
        return Names(full, heads, peppers.isNotEmpty(), peppers.singleOrNull())
    }

    private fun find(step: String, names: Names): List<String> {
        val found = LinkedHashSet<String>()
        for (chunk in chunks(step)) {
            var i = 0
            while (i < chunk.size) {
                var matched = false
                for (len in minOf(names.longest, chunk.size - i) downTo 1) {
                    val key = (i until i + len).joinToString(" ") { chunk[it].singular }
                    var food = names.full[key] ?: (if (len == 1) names.heads[key] else null) ?: continue
                    matched = true
                    val next = chunk.getOrNull(i + len)?.singular
                    if (food == "pepper" && len == 1) {
                        // Ground pepper is never "peppers"; plain "pepper" may be either when the recipe has both.
                        food = when {
                            chunk[i].raw == "peppers" -> names.pluralPepper ?: ""
                            !names.hasVegetablePepper || meansSpice(chunk, i) -> food
                            else -> ""
                        }
                    }
                    val skip = food.isEmpty() ||
                        next in FORM_WORDS ||
                        (len == 1 && key in VERB_LIKE && next in AFTER_VERB)
                    if (!skip) found += food
                    i += if (next in FORM_WORDS) len + 1 else len
                    break
                }
                if (!matched) i++
            }
        }
        return found.toList()
    }

    /**
     * Plain "pepper" in a recipe that also has a fresh pepper: the spice only when it reads like one
     * ("salt and pepper", "season with pepper", "ground pepper"); otherwise it could be either.
     */
    private fun meansSpice(chunk: List<Word>, at: Int): Boolean {
        val before = chunk.subList(maxOf(0, at - 3), at).map { it.singular }
        return before.lastOrNull() in SPICE_WORDS || "salt" in before || "season" in before
    }

    private class Word(val raw: String, val singular: String)

    companion object {
        /** Words that turn the food before them into a different food: "onion powder", "chicken stock". */
        private val FORM_WORDS = setOf(
            "stock", "broth", "bouillon", "sauce", "powder", "extract", "paste", "flake", "seasoning", "cube",
            "oil", "water", "milk", "cream", "butter", "flour", "vinegar", "wine", "noodle", "syrup", "starch",
            "meal", "chip", "leaf", "seed", "jam", "jelly", "spread", "salt",
        )

        /** Last words too vague to stand for a food on their own. */
        private val BAD_HEADS = setOf(
            "sauce", "powder", "paste", "extract", "mix", "seasoning", "water", "juice", "seed", "leaf", "flake",
            "pepper", "nut", "acid", "root", "dressing", "garni", "gum", "germ", "smoke", "soup", "starter",
            "vegetable", "fruit", "palm",
        )

        private val SPICE_WORDS = setOf("black", "white", "ground", "cracked", "freshly", "fresh")

        /** Food names that are also cooking verbs. */
        private val VERB_LIKE = setOf("cream", "roll", "toast", "squash", "preserve", "stuffing", "curry", "date")

        /** Words that follow a verb, not a food: "cream the butter", "roll out", "toast until golden". */
        private val AFTER_VERB = setOf(
            "the", "a", "an", "it", "them", "out", "up", "over", "into", "until", "together", "in", "gently",
            "lightly", "each", "well", "for", "butter", "margarine", "shortening", "sugar", "both", "this",
            "these", "all", "half", "with",
        )

        private val IRREGULAR = mapOf(
            "leaves" to "leaf", "loaves" to "loaf", "halves" to "half", "knives" to "knife", "radishes" to "radish",
            "tomatoes" to "tomato", "potatoes" to "potato", "mangoes" to "mango", "dishes" to "dish",
        )

        /** Same list as tools/recipes/vocab.py, so keys match the alias table. */
        private val NOT_PLURAL = setOf(
            "hummus", "couscous", "asparagus", "molasses", "swiss", "bass", "citrus", "grits", "brussels",
            "peas", "cress", "watercress", "chives", "series", "species", "herbes", "glass", "anise", "bitters",
            "tahini", "jus", "lentils", "oats",
        )

        /** One word made singular, exactly as tools/recipes/vocab.py does it. */
        internal fun singular(word: String): String {
            IRREGULAR[word]?.let { return it }
            if (word in NOT_PLURAL || word.length <= 3) return word
            return when {
                word.endsWith("ies") -> word.dropLast(3) + "y"
                word.endsWith("oes") -> word.dropLast(2)
                word.endsWith("ches") || word.endsWith("shes") || word.endsWith("sses") || word.endsWith("xes") -> word.dropLast(2)
                word.endsWith("ss") || word.endsWith("us") || word.endsWith("is") -> word
                word.endsWith("s") -> word.dropLast(1)
                else -> word
            }
        }

        private val MARKS = Regex("\\p{M}+")
        private val BREAKS = Regex("[.,;:!?()\\[\\]{}\"/|*\\n]+")
        private val NON_LETTERS = Regex("[^a-z ]+")

        /** A phrase as words without accents, apostrophes or punctuation, each made singular. */
        internal fun phraseKey(phrase: String): String = words(phrase).joinToString(" ") { it.singular }

        private fun words(text: String): List<Word> =
            Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
                .replace(MARKS, "")
                .replace("'", "")
                .replace("’", "")
                .replace('-', ' ')
                .replace(NON_LETTERS, " ")
                .split(' ')
                .filter { it.isNotEmpty() }
                .map { Word(it, singular(it)) }

        /** Text cut at punctuation, so a name never spans two sentences or list items. */
        private fun chunks(text: String): List<List<Word>> =
            text.split(BREAKS).map(::words).filter { it.isNotEmpty() }
    }
}
