package com.grabprep.matching

import java.util.Locale

/**
 * Finds the times a recipe step mentions, for cook-mode timers: "bake for 20-25 minutes" gives
 * 25 minutes, "simmer 1 1/2 hours" gives 90. The same rules as tools/recipes/enrich.py.
 */
object StepTimers {
    private val duration = Regex(
        "(\\d+\\s+\\d/\\d|\\d+/\\d+|\\d+(?:[.,]\\d+)?|one|two|three|four|five|six|ten|fifteen|twenty|thirty|forty|forty-five|sixty|a few|several|an?)" +
            "(?:\\s*(?:-|–|to|or)\\s*(\\d+(?:[.,]\\d+)?))?" +
            "\\s*(?:more\\s+|additional\\s+|extra\\s+)?(hours?|hrs?|minutes?|mins?|seconds?|secs?)\\b",
        RegexOption.IGNORE_CASE,
    )
    private val words = mapOf(
        "one" to 1.0, "two" to 2.0, "three" to 3.0, "four" to 4.0, "five" to 5.0, "six" to 6.0, "ten" to 10.0,
        "fifteen" to 15.0, "twenty" to 20.0, "thirty" to 30.0, "forty" to 40.0, "forty-five" to 45.0, "sixty" to 60.0,
        "a few" to 3.0, "several" to 5.0, "a" to 1.0, "an" to 1.0,
    )

    /** Each distinct time the step mentions, in seconds, in the order written. Longer than 12 hours is left out. */
    fun find(step: String): List<Int> {
        val found = LinkedHashSet<Int>()
        for (m in duration.findAll(step)) {
            val first = m.groupValues[1].lowercase()
            val second = m.groupValues[2]
            val unit = m.groupValues[3].lowercase()
            val value = when {
                second.isNotEmpty() -> number(second)
                first.first().isDigit() -> number(first)
                else -> words[first]
            } ?: continue
            val seconds = when {
                unit.startsWith("h") -> value * 3600
                unit.startsWith("m") -> value * 60
                else -> value
            }.toInt()
            if (seconds in 1..12 * 3600) found += seconds
        }
        return found.toList()
    }

    private fun number(text: String): Double? = runCatching {
        text.replace(',', '.').split(Regex("\\s+")).sumOf { part ->
            if ('/' in part) part.substringBefore('/').toDouble() / part.substringAfter('/').toDouble() else part.toDouble()
        }
    }.getOrNull()

    /** "8:00", "1:30:00". */
    fun format(seconds: Int): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s) else String.format(Locale.ROOT, "%d:%02d", m, s)
    }
}
