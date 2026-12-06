package com.grabprep.app.ui.recipes

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.grabprep.app.billing.FreeTier
import com.grabprep.app.billing.UnlockStatus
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
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    RecipesContent(
        state = state,
        notice = notice,
        onBuy = { activity?.let(viewModel::buy) },
        onRestore = viewModel::restore,
        onDismissNotice = viewModel::clearNotice,
        onResetTestUnlock = viewModel::resetTestUnlock,
        onOpenRecipe = onOpenRecipe,
        modifier = modifier,
    )
}

@Composable
fun RecipesContent(
    state: RecipesUiState,
    modifier: Modifier = Modifier,
    notice: String? = null,
    onBuy: () -> Unit = {},
    onRestore: () -> Unit = {},
    onDismissNotice: () -> Unit = {},
    onResetTestUnlock: () -> Unit = {},
    onOpenRecipe: (String) -> Unit = {},
) {
    if (!state.loaded) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val matches = state.matches
    val (ready, more) = matches.partition { it.readyToCook }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (notice != null) {
            item(key = "notice") { NoticeCard(notice, onDismissNotice) }
        }
        if (matches.isEmpty()) {
            item(key = "empty") {
                Text(
                    "Add the food you have in My kitchen, and recipes you can make will show up here.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        if (ready.isNotEmpty()) {
            item(key = "header-ready") { SectionHeader("Ready to cook") }
            items(ready, key = { it.recipe.id }) { RecipeCard(it, onOpenRecipe) }
        }
        if (more.isNotEmpty()) {
            item(key = "header-more") { SectionHeader("Need a few more things") }
            items(more, key = { it.recipe.id }) { RecipeCard(it, onOpenRecipe) }
        }
        if (state.notShownCount > 0) {
            item(key = "not-shown") {
                Text(
                    "Showing the best ${matches.size} of ${matches.size + state.notShownCount} recipes. " +
                        "Add more food to narrow them down.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (state.unlockStatus == UnlockStatus.Pending) {
            item(key = "pending") { PendingCard() }
        } else if (state.hiddenCount > 0) {
            item(key = "unlock") { UnlockCard(state.hiddenCount, state.price, onBuy, onRestore) }
        }
        if (state.testUnlocked) {
            item(key = "reset-test") {
                TextButton(onClick = onResetTestUnlock) { Text("Turn off test unlock") }
            }
        }
    }
}

@Composable
private fun UnlockCard(hiddenCount: Int, price: String?, onBuy: () -> Unit, onRestore: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(hiddenRecipesText(hiddenCount), style = MaterialTheme.typography.titleMedium)
            Text(
                "Unlock Grab&Prep once to see every recipe that fits your kitchen. " +
                    "One payment, no subscription, no account.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onBuy, modifier = Modifier.fillMaxWidth()) { Text(unlockButtonText(price)) }
            TextButton(onClick = onRestore, modifier = Modifier.fillMaxWidth()) {
                Text("Already bought it? Restore purchase")
            }
        }
    }
}

@Composable
private fun PendingCard() {
    Card(Modifier.fillMaxWidth()) {
        Text(
            "Your payment is being processed. Every recipe unlocks as soon as it clears.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun NoticeCard(text: String, onDismiss: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onDismiss) { Text("OK") }
        }
    }
}

internal fun hiddenRecipesText(hiddenCount: Int): String =
    if (hiddenCount == 1) "1 more recipe matches your kitchen" else "$hiddenCount more recipes match your kitchen"

internal fun unlockButtonText(price: String?): String =
    if (price == null) "Unlock all recipes" else "Unlock all recipes for $price"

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
        val all = RecipeMatcher(SampleRecipes.all).rank(listOf("eggs", "bread", "cheese", "tomatoes"))
        val limited = FreeTier.limit(all, unlocked = false)
        RecipesContent(RecipesUiState(matches = limited.visible, hiddenCount = limited.hiddenCount, price = "\$3.99"))
    }
}
