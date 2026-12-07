package com.grabprep.app.ui.privacy

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PolicyTextTest {
    @Test
    fun parsesTitleHeadingsParagraphsAndBullets() {
        val blocks = PolicyText.parse(
            """
            # Policy

            ## Who we are

            First line
            continues here.

            - one
            - two
            """.trimIndent(),
        )
        assertEquals(
            listOf(
                PolicyText.Title("Policy"),
                PolicyText.Heading("Who we are"),
                PolicyText.Paragraph("First line continues here."),
                PolicyText.Bullet("one"),
                PolicyText.Bullet("two"),
            ),
            blocks,
        )
    }

    @Test
    fun linksLeaveOutClosingPunctuation() {
        assertEquals(
            listOf(
                PolicyText.Span("See "),
                PolicyText.Span("https://example.com/a/", "https://example.com/a/"),
                PolicyText.Span("."),
            ),
            PolicyText.spans("See https://example.com/a/."),
        )
    }

    @Test
    fun shippedPolicyUsesOnlyTheSupportedFormat() {
        // Unit tests run from the app module folder.
        val text = File("src/main/assets/$PRIVACY_POLICY_ASSET").readText()
        val blocks = PolicyText.parse(text)
        assertTrue(blocks.first() is PolicyText.Title)
        assertTrue(blocks.count { it is PolicyText.Heading } >= 5)
        // Markdown the app would show as raw symbols.
        blocks.forEach { block ->
            listOf("**", "](", "`", "###").forEach { mark ->
                assertTrue("'$mark' in: ${block.text}", mark !in block.text)
            }
        }
    }
}

/** Each translated policy has the same sections and bullets as the English one, so none falls behind. */
class PolicyTranslationsTest {
    private fun blocks(name: String) = PolicyText.parse(File("src/main/assets/$name").readText())

    @Test
    fun translationsMatchTheEnglishShape() {
        val english = blocks(PRIVACY_POLICY_ASSET)
        // Every translation, including the ones only the public web page uses.
        for (language in listOf("pt", "es", "de", "fr", "it", "ja")) {
            val translated = blocks("privacy-policy.$language.md")
            assertEquals(language, english.count { it is PolicyText.Heading }, translated.count { it is PolicyText.Heading })
            assertEquals(language, english.count { it is PolicyText.Bullet }, translated.count { it is PolicyText.Bullet })
            val text = File("src/main/assets/privacy-policy.$language.md").readText()
            assertTrue(language, "alexstardrinker@gmail.com" in text)
            assertTrue(language, "https://policies.google.com/privacy" in text)
        }
    }

    @Test
    fun unknownLanguageGetsEnglish() {
        assertEquals("privacy-policy.md", privacyPolicyAsset("ko"))
        assertEquals("privacy-policy.md", privacyPolicyAsset("pt"))
        assertEquals("privacy-policy.de.md", privacyPolicyAsset("de"))
    }
}
