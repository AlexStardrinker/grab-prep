package com.grabprep.app.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.grabprep.matching.TextFold
import java.util.Locale

/**
 * Food names in the phone's language. The app keeps every food under its English name (recipes,
 * pictures, the kitchen list on the phone); this only changes what is shown and what can be typed.
 *
 * Read from assets/food-names.tsv: one row per food, the English name first, then one column per
 * language. A cell can hold other names after "|": the first is shown, all of them can be typed.
 */
class FoodNames(
    /** The language column in use ("pt", "ja"...), or null for English. */
    val language: String?,
    /** English name -> the names in [language], shown name first. */
    private val names: Map<String, List<String>>,
) {
    /** Every name a user might type (folded) -> the English name it means. Shown names win over extra names. */
    private val byTyped: Map<String, String> = buildMap {
        names.forEach { (english, local) -> putIfAbsent(TextFold.fold(local.first()), english) }
        names.forEach { (english, local) -> local.drop(1).forEach { putIfAbsent(TextFold.fold(it), english) } }
    }

    val isEnglish: Boolean get() = language == null

    /** The name to show for an English food name; foods without a translation stay as they are. */
    fun show(food: String): String = names[food.trim().lowercase()]?.first() ?: food

    fun showAll(foods: Collection<String>): List<String> = foods.map(::show)

    /** Names that can be typed in this language, each pointing at its English name, for type-ahead. */
    val typeable: Map<String, String> get() = byTyped

    /** What the user typed, as the English name if it is a known food in this language; otherwise unchanged. */
    fun toEnglish(typed: String): String = byTyped[TextFold.fold(typed)] ?: typed

    /**
     * A recipe search in this language, with food names swapped for English ones, since recipes
     * are in English: "frango com arroz" -> "chicken com rice". The longest known name wins.
     */
    fun toEnglishQuery(query: String): String {
        if (isEnglish) return query
        byTyped[TextFold.fold(query)]?.let { return it }
        val words = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val out = ArrayList<String>()
        var i = 0
        while (i < words.size) {
            var matched = false
            for (len in minOf(4, words.size - i) downTo 1) {
                val english = byTyped[TextFold.fold(words.subList(i, i + len).joinToString(" "))] ?: continue
                out += english
                i += len
                matched = true
                break
            }
            if (!matched) out += words[i++]
        }
        return out.joinToString(" ")
    }

    companion object {
        const val ASSET = "food-names.tsv"
        val English = FoodNames(null, emptyMap())

        /** The table's column for [locale], or null when the app has no food names in that language. */
        fun columnFor(locale: Locale, header: List<String>): Int? =
            header.indexOf(locale.language).takeIf { it > 0 }

        fun parse(tsv: String, locale: Locale): FoodNames {
            val lines = tsv.lineSequence().filter { it.isNotBlank() }.toList()
            if (lines.isEmpty()) return English
            val header = lines.first().split('\t')
            val column = columnFor(locale, header) ?: return English
            val names = HashMap<String, List<String>>()
            for (line in lines.drop(1)) {
                val cells = line.split('\t')
                val local = cells.getOrNull(column)?.split('|')?.map { it.trim() }?.filter { it.isNotEmpty() }
                if (!local.isNullOrEmpty()) names[cells[0].trim().lowercase()] = local
            }
            return FoodNames(header[column], names)
        }
    }
}

/** Food names for the screen being drawn. MainActivity provides the ones for the app's language. */
val LocalFoodNames = staticCompositionLocalOf { FoodNames.English }
