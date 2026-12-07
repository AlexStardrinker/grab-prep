package com.grabprep.app.ui.privacy

/**
 * Reads the privacy policy file (assets/privacy-policy.md). The same file builds the public web
 * page (tools/privacy/build_page.py), so the app and the web always say the same thing.
 *
 * Only a small part of Markdown is used: "# " title, "## " headings, "- " bullets and plain
 * paragraphs separated by blank lines. Web addresses in the text become links.
 */
object PolicyText {
    sealed interface Block {
        val text: String
    }

    data class Title(override val text: String) : Block
    data class Heading(override val text: String) : Block
    data class Paragraph(override val text: String) : Block
    data class Bullet(override val text: String) : Block

    fun parse(source: String): List<Block> {
        val blocks = mutableListOf<Block>()
        val paragraph = StringBuilder()
        fun endParagraph() {
            if (paragraph.isNotEmpty()) blocks += Paragraph(paragraph.toString())
            paragraph.clear()
        }
        source.lineSequence().map { it.trim() }.forEach { line ->
            when {
                line.isEmpty() -> endParagraph()
                line.startsWith("## ") -> { endParagraph(); blocks += Heading(line.removePrefix("## ").trim()) }
                line.startsWith("# ") -> { endParagraph(); blocks += Title(line.removePrefix("# ").trim()) }
                line.startsWith("- ") -> { endParagraph(); blocks += Bullet(line.removePrefix("- ").trim()) }
                else -> {
                    if (paragraph.isNotEmpty()) paragraph.append(' ')
                    paragraph.append(line)
                }
            }
        }
        endParagraph()
        return blocks
    }

    /** A piece of text, with [url] set when the piece is a web address. */
    data class Span(val text: String, val url: String? = null)

    private val urlPattern = Regex("""https?://[^\s]+""")

    /** Splits text into plain parts and web addresses (without a sentence's closing punctuation). */
    fun spans(text: String): List<Span> {
        val spans = mutableListOf<Span>()
        var at = 0
        urlPattern.findAll(text).forEach { match ->
            val url = match.value.trimEnd('.', ',', ';', ':', ')')
            if (match.range.first > at) spans += Span(text.substring(at, match.range.first))
            spans += Span(url, url)
            at = match.range.first + url.length
        }
        if (at < text.length) spans += Span(text.substring(at))
        return spans
    }
}
