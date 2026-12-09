package com.grabprep.app.ui.privacy

import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.grabprep.app.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.grabprep.app.ui.components.BackBar
import com.grabprep.app.ui.theme.GrabPrepTheme

/** The privacy policy file shipped in the app; the public web page is built from the same file. */
const val PRIVACY_POLICY_ASSET = "privacy-policy.md"

/**
 * Languages the app shows the privacy policy in: privacy-policy.de.md and so on. It follows the
 * screens, so only fully translated languages; the public web page also has pt, es, fr, it and ja.
 */
val PRIVACY_POLICY_LANGUAGES = listOf("de")

/** The policy file for [language], or the English one when there is no translation. */
fun privacyPolicyAsset(language: String): String =
    if (language in PRIVACY_POLICY_LANGUAGES) "privacy-policy.$language.md" else PRIVACY_POLICY_ASSET

/** The privacy policy, read from the app itself so it works offline. */
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val language = LocalConfiguration.current.locales[0].language
    val blocks = remember(language) {
        val text = context.assets.open(privacyPolicyAsset(language)).bufferedReader().use { it.readText() }
        PolicyText.parse(text)
    }
    Column(modifier) {
        BackBar(onBack = onBack, title = stringResource(R.string.privacy_policy))
        PolicyContent(blocks)
    }
}

@Composable
private fun PolicyContent(blocks: List<PolicyText.Block>, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                // The back bar already names the screen, so the file's own title is left out.
                is PolicyText.Title -> Unit
                is PolicyText.Heading -> Text(
                    block.text,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
                is PolicyText.Paragraph -> Text(linked(block.text), style = MaterialTheme.typography.bodyMedium)
                is PolicyText.Bullet -> Row {
                    Text("•", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        linked(block.text),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 8.dp).weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun linked(text: String): AnnotatedString {
    val linkStyle = TextLinkStyles(
        SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline),
    )
    return buildAnnotatedString {
        PolicyText.spans(text).forEach { span ->
            if (span.url == null) {
                append(span.text)
            } else {
                withLink(LinkAnnotation.Url(span.url, linkStyle)) { append(span.text) }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
internal fun PolicyPreview() {
    GrabPrepTheme {
        PolicyContent(
            PolicyText.parse(
                "# Title\n\n## Heading\n\nA paragraph with a link: https://example.com.\n\n- A bullet\n- Another",
            ),
        )
    }
}
