package com.grabprep.app.ui.credits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.grabprep.app.GrabPrepApp
import com.grabprep.app.ui.components.BackBar
import com.grabprep.app.ui.theme.GrabPrepTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** "Recipe sources and licences": the attribution the recipe licences ask for. */
@Composable
fun CreditsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as GrabPrepApp
    val counts by produceState(emptyMap<String, Int>()) {
        value = withContext(Dispatchers.IO) { app.bundledRecipes.countsBySource() }
    }
    Column(modifier) {
        BackBar(onBack = onBack, title = "About and credits")
        CreditsContent(counts)
    }
}

@Composable
fun CreditsContent(counts: Map<String, Int>, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Recipe sources and licences", style = MaterialTheme.typography.titleLarge)
        Text(
            "Grab&Prep's recipes come from two open recipe collections. Each recipe page names its author " +
                "and links to the original.",
            style = MaterialTheme.typography.bodyLarge,
        )

        SourceBlock(
            name = "Foodista",
            count = counts["foodista"],
            body = link(
                "Community recipes from Foodista (foodista.com), by their individual authors, used under the ",
                "Creative Commons Attribution 3.0 licence (CC BY 3.0)",
                "https://creativecommons.org/licenses/by/3.0/",
                ". Text taken from the Common Pile copy of Foodista.",
            ),
        )
        SourceBlock(
            name = "Wikibooks Cookbook",
            count = counts["wikibooks"],
            body = link(
                "Recipes from the English Wikibooks Cookbook (en.wikibooks.org/wiki/Cookbook), by Wikibooks " +
                    "contributors, used under the ",
                "Creative Commons Attribution-ShareAlike 4.0 licence (CC BY-SA 4.0)",
                "https://creativecommons.org/licenses/by-sa/4.0/",
                ". Our adapted versions of these recipes are shared under the same licence.",
            ),
        )

        Text("Changes we made", style = MaterialTheme.typography.titleMedium)
        Text(
            "Recipes were reformatted, introductions and photos were left out, and each ingredient was given " +
                "a simple food name so the app can match recipes to the food you have. The original wording " +
                "of ingredients and steps is kept. No endorsement by the authors or sources is implied.",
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
private fun SourceBlock(name: String, count: Int?, body: AnnotatedString) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            if (count != null) "$name ($count recipes)" else name,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(body, style = MaterialTheme.typography.bodyMedium)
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
    GrabPrepTheme { CreditsContent(mapOf("foodista" to 12889, "wikibooks" to 2111)) }
}
