package com.grabprep.app.ui.recipes

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.grabprep.app.R
import com.grabprep.app.billing.FreeTier
import com.grabprep.app.billing.UnlockStatus
import com.grabprep.app.data.recipes.RecipeRows
import com.grabprep.app.data.recipes.SampleRecipes
import com.grabprep.app.ui.components.EmptyState
import com.grabprep.app.ui.components.Plate
import com.grabprep.app.ui.components.ScreenTitle
import com.grabprep.app.ui.theme.GrabPrepTheme
import com.grabprep.matching.Recipe
import com.grabprep.matching.RecipeMatch
import com.grabprep.matching.RecipeMatcher

@Composable
fun RecipesScreen(
    onOpenRecipe: (String) -> Unit,
    onOpenCredits: () -> Unit,
    onGoToKitchen: () -> Unit,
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
        onOpenCredits = onOpenCredits,
        onGoToKitchen = onGoToKitchen,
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
    onOpenCredits: () -> Unit = {},
    onGoToKitchen: () -> Unit = {},
) {
    Column(modifier.fillMaxSize()) {
        ScreenTitle("Cook tonight") {
            IconButton(onClick = onOpenCredits) {
                Icon(painterResource(R.drawable.ic_settings), contentDescription = "About and credits")
            }
        }
        if (!state.loaded) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        RecipeList(state, notice, onBuy, onRestore, onDismissNotice, onResetTestUnlock, onOpenRecipe, onGoToKitchen)
    }
}

@Composable
private fun RecipeList(
    state: RecipesUiState,
    notice: String?,
    onBuy: () -> Unit,
    onRestore: () -> Unit,
    onDismissNotice: () -> Unit,
    onResetTestUnlock: () -> Unit,
    onOpenRecipe: (String) -> Unit,
    onGoToKitchen: () -> Unit,
) {
    val matches = state.matches
    val (ready, more) = matches.partition { it.readyToCook }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (notice != null) {
            item(key = "notice") { NoticeCard(notice, onDismissNotice) }
        }
        if (matches.isEmpty() && state.hiddenCount == 0) {
            item(key = "empty") {
                EmptyState(
                    icon = R.drawable.ic_kitchen,
                    title = "What's in your kitchen?",
                    body = "Add a few foods you have at home, and the dishes you can cook tonight show up here.",
                    actionLabel = "Add food",
                    onAction = onGoToKitchen,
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
        colors = CardDefaults.cardColors(containerColor = GrabPrepTheme.extra.panel, contentColor = GrabPrepTheme.extra.onPanel),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = GrabPrepTheme.extra.panel, contentColor = GrabPrepTheme.extra.onPanel),
    ) {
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
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ),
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
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp).semantics { heading() },
    )
}

@Composable
private fun RecipeCard(match: RecipeMatch, onOpenRecipe: (String) -> Unit) {
    val foods = remember(match.recipe.id) { match.recipe.ingredients.map { it.name } }
    Card(
        onClick = { onOpenRecipe(match.recipe.id) },
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Plate(foods, size = 52.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(match.recipe.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = if (match.missing.isEmpty()) GrabPrepTheme.extra.have else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            ),
                        ) { append(statusText(match)) }
                        val facts = factsText(match.recipe)
                        if (facts.isNotEmpty()) append("  ·  $facts")
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    usesText(match),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** "You have everything", "Needs butter", or "Needs 3 more". */
internal fun statusText(match: RecipeMatch): String = when (match.missing.size) {
    0 -> "You have everything"
    1 -> "Needs ${match.missing.first()}"
    else -> "Needs ${match.missing.size} more"
}

/** "25 min · 6 steps"; parts the recipe doesn't state are left out. */
internal fun factsText(recipe: Recipe): String = listOfNotNull(
    recipe.minutes?.let { RecipeRows.durationText(it) },
    recipe.stepCount.takeIf { it > 0 }?.let { if (it == 1) "1 step" else "$it steps" },
).joinToString(" · ")

internal fun usesText(match: RecipeMatch): String = "Uses ${match.used.joinToString(", ")}"

@Preview(showBackground = true)
@Composable
private fun RecipesContentPreview() {
    GrabPrepTheme {
        val all = RecipeMatcher(SampleRecipes.all).rank(listOf("eggs", "bread", "cheese", "tomatoes"))
        val limited = FreeTier.limit(all, unlocked = false)
        RecipesContent(RecipesUiState(matches = limited.visible, hiddenCount = limited.hiddenCount, price = "\$3.99"))
    }
}
