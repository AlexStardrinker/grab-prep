package com.grabprep.app.ui.recipe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.grabprep.app.GrabPrepApp
import com.grabprep.app.data.recipes.IngredientLine
import com.grabprep.app.data.recipes.RecipeDetail
import com.grabprep.app.data.recipes.RecipeSource
import com.grabprep.app.ui.components.BackBar
import com.grabprep.app.ui.components.Plate
import com.grabprep.app.ui.theme.GrabPrepTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface DetailState {
    data object Loading : DetailState
    data object NotFound : DetailState
    data class Loaded(val detail: RecipeDetail) : DetailState
}

@Composable
fun RecipeDetailScreen(recipeId: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as GrabPrepApp
    val state by produceState<DetailState>(DetailState.Loading, recipeId) {
        value = withContext(Dispatchers.IO) {
            app.bundledRecipes.detail(recipeId)?.let { DetailState.Loaded(it) } ?: DetailState.NotFound
        }
    }
    Column(modifier) {
        BackBar(onBack = onBack)
        when (val s = state) {
            DetailState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            DetailState.NotFound -> Text("This recipe could not be found.", Modifier.padding(16.dp))
            is DetailState.Loaded -> RecipeDetailContent(s.detail)
        }
    }
}

@Composable
fun RecipeDetailContent(detail: RecipeDetail, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            Box(Modifier.fillMaxWidth().padding(bottom = 12.dp), contentAlignment = Alignment.Center) {
                Plate(detail.foods, size = 112.dp)
            }
        }
        item {
            Text(
                detail.title,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
        }
        item {
            Text(
                "By ${detail.author} · ${detail.source.name}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item { SectionTitle("Ingredients") }
        itemsIndexed(detail.ingredients) { _, line -> IngredientRow(line) }
        item { SectionTitle("Steps") }
        itemsIndexed(detail.steps) { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${index + 1}.", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Text(step, style = MaterialTheme.typography.bodyLarge)
            }
        }
        item {
            HorizontalDivider(Modifier.padding(top = 16.dp, bottom = 8.dp))
            Text(attribution(detail), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
    )
}

@Composable
private fun IngredientRow(line: IngredientLine) {
    if (line.isHeading) {
        Text(line.text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
    } else {
        Text("• ${line.text}", style = MaterialTheme.typography.bodyLarge)
    }
}

/** The credit line CC BY and CC BY-SA require: who made it, where it's from, the licence, and that it was changed. */
@Composable
private fun attribution(detail: RecipeDetail) = buildAnnotatedString {
    val linkStyle = TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline))
    append("\"${detail.title}\" by ${detail.author}, from ")
    withLink(LinkAnnotation.Url(detail.url, linkStyle)) { append(detail.source.name) }
    append(", licensed under ")
    withLink(LinkAnnotation.Url(detail.source.licenceUrl, linkStyle)) { append(detail.source.licence) }
    append(". Adapted for Grab&Prep: reformatted, and ingredient names simplified for matching.")
}

@Preview(showBackground = true)
@Composable
private fun RecipeDetailPreview() {
    GrabPrepTheme {
        RecipeDetailContent(
            RecipeDetail(
                id = "1",
                title = "Cheese omelette",
                author = "Wikibooks contributors",
                url = "https://en.wikibooks.org/wiki/Cookbook:Omelette",
                source = RecipeSource("wikibooks", "Wikibooks Cookbook", "CC BY-SA 4.0", "https://creativecommons.org/licenses/by-sa/4.0/"),
                foods = listOf("eggs", "cheese", "butter"),
                ingredients = listOf(IngredientLine("For the eggs", true), IngredientLine("2 eggs", false), IngredientLine("30 g cheese, grated", false)),
                steps = listOf("Beat the eggs.", "Cook in butter, add the cheese and fold."),
            ),
        )
    }
}
