package com.grabprep.matching

/**
 * Ingredient type-ahead and quick picks, built from the ingredients the recipes actually use,
 * so every suggestion can lead to a recipe.
 */
class IngredientSearch(
    recipes: List<Recipe>,
    private val normalizer: IngredientNormalizer = IngredientNormalizer(),
    staples: Set<String> = RecipeMatcher.DEFAULT_STAPLES,
    aliases: Map<String, String> = IngredientNormalizer.DEFAULT_ALIASES,
    /**
     * False when [aliases] hold the names in the user's language: English names are then not
     * matched, so typing "ca" in Portuguese doesn't offer carrots (shown as "cenouras").
     */
    private val matchEnglishNames: Boolean = true,
) {
    private class Entry(val key: String, val label: String, val recipeCount: Int)

    private val entries: List<Entry>
    private val byKey: Map<String, Entry>
    private val stapleKeys: Set<String> = staples.map(normalizer::key).toSet()

    /** Other names a user might type, pointing at the key they mean ("scallion" -> "green onion"). */
    private val aliasTerms: List<Pair<String, String>> =
        aliases.map { (alias, target) -> TextFold.fold(alias) to normalizer.key(target) }

    init {
        val counts = HashMap<String, Int>()
        val labels = HashMap<String, MutableMap<String, Int>>()
        for (recipe in recipes) {
            val keysInRecipe = HashSet<String>()
            for (ingredient in recipe.ingredients) {
                val key = normalizer.key(ingredient.name)
                if (key.isEmpty() || !keysInRecipe.add(key)) continue
                counts[key] = (counts[key] ?: 0) + 1
                val label = ingredient.name.trim().replace(WHITESPACE, " ").lowercase()
                val forKey = labels.getOrPut(key) { HashMap() }
                forKey[label] = (forKey[label] ?: 0) + 1
            }
        }
        entries = counts.map { (key, count) ->
            // Show the spelling recipes use most, falling back to the key for ties.
            val label = labels[key].orEmpty().entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.length })
                .firstOrNull()?.key ?: key
            Entry(key, label, count)
        }.sortedWith(compareByDescending<Entry> { it.recipeCount }.thenBy { it.label })
        byKey = entries.associateBy { it.key }
    }

    /**
     * Suggestions for what the user is typing. Names starting with the query come first, then
     * names with a word starting with it, then names containing it, then near-misses with a typo (3+ letters typed; typos from 5); more common foods first.
     * Foods already in [exclude] (raw names) are left out.
     */
    fun suggest(query: String, limit: Int = 8, exclude: Collection<String> = emptyList()): List<String> {
        val q = TextFold.fold(query)
        val excluded = exclude.map(normalizer::key).toSet()
        if (q.isEmpty()) return emptyList()

        val scored = HashMap<String, Int>()
        fun consider(key: String, text: String) {
            val score = when {
                text.startsWith(q) -> 0
                text.split(' ').any { it.startsWith(q) } -> 1
                q.length >= 3 && text.contains(q) -> 2
                q.length >= 5 -> 3 * 1000 + 100 * (text.split(' ').minOf { typoDistance(q, it) }.takeIf { it <= maxTypos(q) } ?: return) + text.length
                else -> return
            }
            val previous = scored[key]
            if (previous == null || score < previous) scored[key] = score
        }
        if (matchEnglishNames) {
            for (entry in entries) {
                if (entry.key in excluded) continue
                consider(entry.key, entry.label)
                consider(entry.key, entry.key)
            }
        }
        for ((alias, target) in aliasTerms) {
            if (target in byKey && target !in excluded) consider(target, alias)
        }

        return scored.entries
            .sortedWith(compareBy<Map.Entry<String, Int>> { it.value }.thenByDescending { byKey.getValue(it.key).recipeCount }.thenBy { byKey.getValue(it.key).label })
            .take(limit)
            .map { byKey.getValue(it.key).label }
    }

    /** Every food, the more common first, for browsing; foods in [exclude] (raw names) are left out. */
    fun all(exclude: Collection<String> = emptyList()): List<String> {
        val excluded = exclude.map(normalizer::key).toSet()
        return entries.filter { it.key !in excluded }.map { it.label }
    }

    private fun maxTypos(q: String) = if (q.length >= 8) 2 else 1

    /** Fewest typos between [q] and the start of [word] (large when nothing is close). */
    private fun typoDistance(q: String, word: String): Int =
        (q.length - 1..q.length + 1).filter { it <= word.length }.minOfOrNull { editDistance(q, word.take(it)) } ?: Int.MAX_VALUE / 2

    private fun editDistance(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            for (j in 1..b.length) {
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            prev = cur
        }
        return prev[b.length]
    }

    /**
     * One-tap picks: the user's [recent] foods first, then the foods most recipes use.
     * Staples (always assumed on hand) and foods in [exclude] are left out.
     */
    fun quickPicks(limit: Int = 12, exclude: Collection<String> = emptyList(), recent: List<String> = emptyList()): List<String> {
        val excluded = exclude.map(normalizer::key).toHashSet()
        val picks = ArrayList<String>()
        fun add(key: String, label: String) {
            if (picks.size >= limit || key.isEmpty() || key in excluded || key in stapleKeys) return
            excluded += key
            picks += label
        }
        for (raw in recent) {
            val key = normalizer.key(raw)
            add(key, byKey[key]?.label ?: raw.trim().lowercase())
        }
        for (entry in entries) add(entry.key, entry.label)
        return picks
    }

    private companion object {
        val WHITESPACE = Regex("\\s+")
    }
}
