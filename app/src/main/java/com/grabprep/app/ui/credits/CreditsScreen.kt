package com.grabprep.app.ui.credits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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

/** "About and credits": the privacy policy, the font and icon licences, and who drew the pictures. */
@Composable
fun CreditsScreen(onBack: () -> Unit, onOpenPrivacyPolicy: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        BackBar(onBack = onBack, title = "About and credits")
        CreditsContent(onOpenPrivacyPolicy)
    }
}

@Composable
fun CreditsContent(onOpenPrivacyPolicy: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Privacy", style = MaterialTheme.typography.titleMedium)
        Text(
            "Grab&Prep has no account, no ads and no tracking. Your kitchen list and saved recipes stay on this phone.",
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedButton(onClick = onOpenPrivacyPolicy) { Text("Read the privacy policy") }

        Text("Pictures", style = MaterialTheme.typography.titleMedium)
        Text(
            "The food and dish pictures were drawn for Grab&Prep.",
            style = MaterialTheme.typography.bodyMedium,
        )

        Text("Font", style = MaterialTheme.typography.titleMedium)
        Text(
            link(
                "Grab&Prep uses the Figtree typeface, copyright 2022 The Figtree Project Authors, used under the ",
                "SIL Open Font License 1.1",
                "https://openfontlicense.org/",
                ".",
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text("Icons", style = MaterialTheme.typography.titleMedium)
        Text(
            link(
                "Icons from Google's Material Icons, used under the ",
                "Apache License 2.0",
                "https://www.apache.org/licenses/LICENSE-2.0",
                ".",
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun link(before: String, text: String, url: String, after: String) = buildAnnotatedString {
    append(before)
    withLink(
        LinkAnnotation.Url(
            url,
            TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)),
        ),
    ) { append(text) }
    append(after)
}

@Preview(showBackground = true)
@Composable
private fun CreditsPreview() {
    GrabPrepTheme { CreditsContent(onOpenPrivacyPolicy = {}) }
}
