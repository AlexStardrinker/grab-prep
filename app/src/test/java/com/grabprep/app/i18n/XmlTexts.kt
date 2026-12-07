package com.grabprep.app.i18n

import com.grabprep.app.R
import org.w3c.dom.Element
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/**
 * [Texts] read straight from res/values(-xx)/strings.xml, so text functions can be checked on the
 * JVM in every language without a phone. Plural rules cover the app's languages.
 */
class XmlTexts(val language: String = "en") : Texts {
    val strings: Map<String, String>
    val plurals: Map<String, Map<String, String>>

    init {
        val (s, p) = read(language)
        strings = s
        plurals = p
    }

    override fun get(id: Int, vararg args: Any): String {
        val text = strings[nameOf(id, R.string::class.java)] ?: error("No string ${nameOf(id, R.string::class.java)} in $language")
        return if (args.isEmpty()) text else String.format(Locale.forLanguageTag(language), text, *args)
    }

    override fun plural(id: Int, count: Int, vararg args: Any): String {
        val name = nameOf(id, R.plurals::class.java)
        val items = plurals[name] ?: error("No plurals $name in $language")
        val text = items[quantity(count)] ?: items.getValue("other")
        val values = if (args.isEmpty()) arrayOf<Any>(count) else args
        return String.format(Locale.forLanguageTag(language), text, *values)
    }

    private fun quantity(n: Int): String = when (language) {
        "ja" -> "other"
        "pt", "fr" -> if (n == 0 || n == 1) "one" else "other"
        else -> if (n == 1) "one" else "other"
    }

    companion object {
        val LANGUAGES = listOf("en", "pt", "es", "de", "fr", "it", "ja")

        fun file(language: String): File =
            File(if (language == "en") "src/main/res/values/strings.xml" else "src/main/res/values-$language/strings.xml")

        private fun nameOf(id: Int, type: Class<*>): String =
            type.fields.first { it.getInt(null) == id }.name

        /** Undoes Android's string escapes: \" \' \n   and so on. */
        fun unescape(raw: String): String {
            // Like Android: unescaped double quotes are dropped and keep the spaces inside them;
            // elsewhere runs of spaces become one and leading/trailing spaces are trimmed.
            val out = StringBuilder()
            var kept = 0 // length of out that must not be trimmed from the end
            var quoted = false
            var i = 0
            while (i < raw.length) {
                val c = raw[i]
                if (c == '"') {
                    quoted = !quoted
                    i++
                    kept = out.length
                } else if (!quoted && c.isWhitespace()) {
                    if (out.isNotEmpty() && !(out.last() == ' ' && out.length > kept)) out.append(' ')
                    i++
                } else if (c == '\\' && i + 1 < raw.length) {
                    val next = raw[i + 1]
                    when (next) {
                        'n' -> out.append('\n')
                        't' -> out.append('\t')
                        'u' -> {
                            out.append(raw.substring(i + 2, i + 6).toInt(16).toChar())
                            i += 4
                        }
                        else -> out.append(next)
                    }
                    i += 2
                    kept = out.length
                } else {
                    out.append(c)
                    i++
                    if (quoted) kept = out.length
                }
            }
            while (out.length > kept && out.isNotEmpty() && out.last() == ' ') out.setLength(out.length - 1)
            return out.toString()
        }

        fun read(language: String): Pair<Map<String, String>, Map<String, Map<String, String>>> {
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file(language))
            val strings = LinkedHashMap<String, String>()
            val stringNodes = doc.getElementsByTagName("string")
            for (i in 0 until stringNodes.length) {
                val e = stringNodes.item(i) as Element
                strings[e.getAttribute("name")] = unescape(e.textContent)
            }
            val plurals = LinkedHashMap<String, Map<String, String>>()
            val pluralNodes = doc.getElementsByTagName("plurals")
            for (i in 0 until pluralNodes.length) {
                val e = pluralNodes.item(i) as Element
                val items = LinkedHashMap<String, String>()
                val itemNodes = e.getElementsByTagName("item")
                for (j in 0 until itemNodes.length) {
                    val item = itemNodes.item(j) as Element
                    items[item.getAttribute("quantity")] = unescape(item.textContent)
                }
                plurals[e.getAttribute("name")] = items
            }
            return strings to plurals
        }

        /** Names of strings marked translatable="false". */
        fun untranslatable(): Set<String> {
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file("en"))
            val nodes = doc.getElementsByTagName("string")
            return (0 until nodes.length).map { nodes.item(it) as Element }
                .filter { it.getAttribute("translatable") == "false" }.map { it.getAttribute("name") }.toSet()
        }
    }
}
