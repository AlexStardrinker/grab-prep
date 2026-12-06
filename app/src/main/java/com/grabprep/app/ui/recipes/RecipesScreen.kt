package com.grabprep.app.ui.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.grabprep.app.data.recipes.SampleRecipes
import com.grabprep.app.ui.theme.GrabPrepTheme
import com.grabprep.matching.RecipeMatch
import com.grabprep.matching.RecipeMatcher

@Composable
fun RecipesScreen(
    onOpenRecipe: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecipesViewModel = viewModel(factory = RecipesViewModel.Factory),
) {
    when (val state = viewModel.state.collectAsStateWithLifecycle().value) {
        RecipesState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is RecipesState.Ready -> RecipesContent(
            matches = state.matches,
            totalMatches = state.totalMatches,
            onOpenRecipe = onOpenRecipe,
            modifier = modifier,
        )
    }
}

@Composable
fun RecipesContent(
    matches: List<RecipeMatch>,
    modifier: Modifier = Modifier,
    totalMatches: Int = matches.size,
    onOpenRecipe: (String) -> Unit = {},
) {
    if (matches.isEmpty()) {
        Text(
            "Add the food you have in My kitchen, and recipes you can make will show up here.",
            style = MaterialTheme.typography.bodyLarge,
            modifier = modifier.padding(16.dp),
        )
        return
    }

    val (ready, more) = matches.partition { it.readyToCook }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (ready.isNotEmpty()) {
            item(key = "header-ready") { SectionHeader("Ready to cook") }
            items(ready, key = { it.recipe.id }) { RecipeCard(it, onOpenRecipe) }
        }
        if (more.isNotEmpty()) {
            item(key = "header-more") { SectionHeader("Need a few more things") }
            items(more, key = { it.recipe.id }) { RecipeCard(it, onOpenRecipe) }
        }
        if (totalMatches > matches.size) {
            item(key = "footer-more") {
                Text(
                    "Showing the best ${matches.size} of $totalMatches recipes. Add more food to narrow them down.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun RecipeCard(match: RecipeMatch, onOpenRecipe: (String) -> Unit) {
    Card(onClick = { onOpenRecipe(match.recipe.id) }, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(match.recipe.title, style = MaterialTheme.typography.titleMedium)
            Text(usesText(match), style = MaterialTheme.typography.bodyMedium)
            Text(
                missingText(match),
                style = MaterialTheme.typography.bodyMedium,
                color = if (match.missing.isEmpty()) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
        }
    }
}

internal fun usesText(match: RecipeMatch): String {
    val n = match.usedCount
    val foods = if (n == 1) "food" else "foods"
    return "Uses $n of your $foods: ${match.used.joinToString(", ")}"
}

internal fun missingText(match: RecipeMatch): String =
    if (match.missing.isEmpty()) "You have everything" else "Missing: ${match.missing.joinToString(", ")}"

@Preview(showBackground = true)
@Composable
private fun RecipesContentPreview() {
    GrabPrepTheme {
        RecipesContent(RecipeMatcher(SampleRecipes.all).rank(listOf("eggs", "bread", "cheese", "tomatoes")))
    }
}
