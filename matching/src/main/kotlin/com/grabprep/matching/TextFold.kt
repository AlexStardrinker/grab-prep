package com.grabprep.matching

import java.text.Normalizer

/**
 * Makes typed text comparable: lower case, single spaces, and accents dropped so "limao" finds
 * "limão" and "creme" finds "crème". Japanese voicing marks are kept, so が stays different from か.
 */
object TextFold {
    private val whitespace = Regex("""\s+""")
    private val accents = Regex("[\\p{Mn}&&[^\u3099\u309A]]")

    fun fold(text: String): String {
        val plain = accents.replace(Normalizer.normalize(text.trim().lowercase(), Normalizer.Form.NFD), "")
        return Normalizer.normalize(plain, Normalizer.Form.NFC).replace(whitespace, " ")
    }
}
