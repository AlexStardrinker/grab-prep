package com.grabprep.app.ui.recipes

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.grabprep.app.R
import com.grabprep.app.billing.FreeTier
import com.grabprep.app.billing.UnlockStatus
import com.grabprep.app.data.recipes.RecipeRows
import com.grabprep.app.data.recipes.SampleRecipes
import com.grabprep.app.ui.components.EmptyState
import com.grabprep.app.ui.art.DishPicture
import com.grabprep.app.ui.components.ScreenTitle
import com.grabprep.app.ui.theme.GrabPrepTheme
import com.grabprep.matching.BuyOneThing
import com.grabprep.matching.KitchenInsights
import com.grabprep.matching.Recipe
import com.grabprep.matching.RecipeMatch
import com.grabprep.matching.RecipeMatcher

/** Everything the user can do on Cook tonight. */
data class CookActions(
    val onOpenRecipe: (String) -> Unit = {},
    val onOpenCredits: () -> Unit = {},
    val onGoToKitchen: () -> Unit = {},
    val onSelectMeal: (MealChip) -> Unit = {},
    val onToggleQuick: () -> Unit = {},
    val onUseUp: (String?) -> Unit = {},
    val onShowMore: () -> Unit = {},
    val onSearch: (String) -> Unit = {},
    val onBuy: () -> Unit = {},
    val onRestore: () -> Unit = {},
    val onDismissNotice: () -> Unit = {},
    val onResetTestUnlock: () -> Unit = {},
)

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
    val actions = remember(viewModel, activity, onOpenRecipe, onOpenCredits, onGoToKitchen) {
        CookActions(
            onOpenRecipe = onOpenRecipe,
            onOpenCredits = onOpenCredits,
            onGoToKitchen = onGoToKitchen,
            onSelectMeal = viewModel::selectMeal,
            onToggleQuick = viewModel::toggleQuick,
            onUseUp = viewModel::useUp,
            onShowMore = viewModel::showMore,
            onSearch = viewModel::search,
            onBuy = { activity?.let(viewModel::buy) },
            onRestore = viewModel::restore,
            onDismissNotice = viewModel::clearNotice,
            onResetTestUnlock = viewModel::resetTestUnlock,
        )
    }
    RecipesContent(state = state, notice = notice, actions = actions, modifier = modifier)
}

@Composable
fun RecipesContent(
    state: RecipesUiState,
    modifier: Modifier = Modifier,
    notice: String? = null,
    actions: CookActions = CookActions(),
) {
    Column(modifier.fillMaxSize()) {
        ScreenTitle("Cook tonight") {
            IconButton(onClick = actions.onOpenCredits) {
                Icon(painterResource(R.drawable.ic_settings), contentDescription = "Settings and credits")
            }
        }
        if (!state.loaded) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        SearchField(actions.onSearch, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
        if (state.kitchenFoods.isEmpty() && !state.controls.searching) {
            EmptyState(
                icon = R.drawable.ic_kitchen,
                title = "What's in your kitchen?",
                body = "Add a few foods you have at home, and the dishes you can cook tonight show up here.",
                actionLabel = "Add food",
                onAction = actions.onGoToKitchen,
            )
            return@Column
        }
        RecipeList(state, notice, actions)
    }
}

@Composable
private fun RecipeList(state: RecipesUiState, notice: String?, actions: CookActions) {
    val matches = state.matches
    val (ready, more) = matches.partition { it.readyToCook }
    val noun = state.controls.noun
    val searching = state.controls.searching
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (searching) {
            item(key = "search-summary") {
                Text(
                    searchSummary(matches.size + state.notShownCount + state.hiddenCount, state.controls.query),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        } else {
            item(key = "summary") { Summary(state, Modifier.padding(horizontal = 16.dp)) }
            item(key = "chips") { FilterRow(state, actions) }
        }
        if (notice != null) {
            item(key = "notice") { NoticeCard(notice, actions.onDismissNotice, Modifier.padding(horizontal = 16.dp)) }
        }
        if (searching && matches.isEmpty() && state.hiddenCount == 0) {
            item(key = "empty-search") {
                EmptyState(
                    icon = R.drawable.ic_search,
                    title = "No recipes match \"${state.controls.query}\"",
                    body = "Check the spelling, or search for one food or dish name.",
                )
            }
        } else if (matches.isEmpty() && state.hiddenCount == 0) {
            item(key = "empty") {
                EmptyState(
                    icon = R.drawable.ic_cook,
                    title = noMatchesTitle(state.controls),
                    body = "Try another filter, or add more of what you have in My kitchen.",
                    actionLabel = if (state.controls != CookControls()) "Show all dinners" else "Add food",
                    onAction = {
                        if (state.controls != CookControls()) {
                            actions.onSelectMeal(MealChip.Dinner)
                            if (state.controls.quick) actions.onToggleQuick()
                            actions.onUseUp(null)
                        } else {
                            actions.onGoToKitchen()
                        }
                    },
                )
            }
        }
        if (ready.isNotEmpty()) {
            item(key = "header-ready") { SectionHeader("Ready to cook") }
            items(ready, key = { it.recipe.id }) { RecipeCard(it, actions.onOpenRecipe, Modifier.padding(horizontal = 16.dp)) }
        }
        if (more.isNotEmpty()) {
            item(key = "header-more") { SectionHeader("Need a few more things") }
            items(more, key = { it.recipe.id }) { RecipeCard(it, actions.onOpenRecipe, Modifier.padding(horizontal = 16.dp)) }
        }
        if (state.notShownCount > 0) {
            item(key = "show-more") {
                OutlinedButton(
                    onClick = actions.onShowMore,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) { Text("Show more $noun (${state.notShownCount} left)") }
            }
        }
        if (state.unlockStatus == UnlockStatus.Pending) {
            item(key = "pending") { PendingCard(Modifier.padding(horizontal = 16.dp)) }
        } else if (state.hiddenCount > 0) {
            item(key = "unlock") {
                UnlockCard(state.hiddenCount, noun, state.price, actions.onBuy, actions.onRestore, Modifier.padding(horizontal = 16.dp))
            }
        }
        state.buyOneThing?.let { buy ->
            item(key = "buy-one") { BuyOneThingCard(buy, Modifier.padding(horizontal = 16.dp)) }
        }
        if (state.testUnlocked) {
            item(key = "reset-test") {
                TextButton(onClick = actions.onResetTestUnlock, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text("Turn off test unlock")
                }
            }
        }
    }
}

/** The recipe search box. Holds its own text so typing stays instant; the list follows after a short pause. */
@Composable
private fun SearchField(onSearch: (String) -> Unit, modifier: Modifier = Modifier) {
    var text by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it
            onSearch(it)
        },
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text("Search recipes") },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = if (text.isNotEmpty()) {
            {
                IconButton(onClick = {
                    text = ""
                    onSearch("")
                    focus.clearFocus()
                }) { Icon(painterResource(R.drawable.ic_close), contentDescription = "Clear search") }
            }
        } else {
            null
        },
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
    )
}

/** "24 dishes you can make now, from 17 foods in your kitchen." */
@Composable
private fun Summary(state: RecipesUiState, modifier: Modifier = Modifier) {
    val extra = GrabPrepTheme.extra
    Column(
        modifier
            .fillMaxWidth()
            .background(extra.panel, MaterialTheme.shapes.large)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)) {
                    append(state.cookableNow.toString())
                }
                append("  ")
                append(cookableText(state.cookableNow, state.controls.meal))
            },
            style = MaterialTheme.typography.titleMedium,
            color = extra.onPanel,
        )
        Text(
            summaryDetail(state.kitchenFoods.size, state.controls.useUp),
            style = MaterialTheme.typography.bodyMedium,
            color = extra.onPanel.copy(alpha = 0.75f),
        )
    }
}

@Composable
private fun FilterRow(state: RecipesUiState, actions: CookActions) {
    val c = state.controls
    var useUpOpen by remember { mutableStateOf(false) }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(MealChip.entries, key = { it.name }) { chip ->
            FilterChip(
                selected = c.meal == chip,
                onClick = { actions.onSelectMeal(chip) },
                label = { Text(chip.label) },
            )
        }
        item(key = "quick") {
            FilterChip(
                selected = c.quick,
                onClick = actions.onToggleQuick,
                label = { Text("Under ${RecipesViewModel.QUICK_MINUTES} min") },
            )
        }
        item(key = "use-up") {
            Box {
                FilterChip(
                    selected = c.useUp != null,
                    onClick = { if (c.useUp != null) actions.onUseUp(null) else useUpOpen = true },
                    label = { Text(if (c.useUp != null) "Using up ${c.useUp}" else "Use this up") },
                    trailingIcon = if (c.useUp != null) {
                        { Icon(painterResource(R.drawable.ic_close), contentDescription = "Stop using up ${c.useUp}") }
                    } else {
                        null
                    },
                )
                DropdownMenu(expanded = useUpOpen, onDismissRequest = { useUpOpen = false }) {
                    Text(
                        "Pick a food to use up",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    state.kitchenFoods.forEach { food ->
                        DropdownMenuItem(
                            text = { Text(food) },
                            onClick = {
                                useUpOpen = false
                                actions.onUseUp(food)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnlockCard(
    hiddenCount: Int,
    noun: String,
    price: String?,
    onBuy: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(hiddenRecipesText(hiddenCount, noun), style = MaterialTheme.typography.titleMedium)
            Text(
                "Unlock Grab&Prep once and see every recipe that fits your kitchen. " +
                    "${price ?: "One payment"}, yours forever. No subscription, no account.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onBuy, modifier = Modifier.fillMaxWidth()) { Text(unlockButtonText(price)) }
            TextButton(onClick = onRestore, modifier = Modifier.fillMaxWidth()) {
                Text("Already bought it? Restore purchase")
            }
        }
    }
}

@Composable
private fun BuyOneThingCard(buy: BuyOneThing, modifier: Modifier = Modifier) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Buy ${buy.food}") }
            append(" and you can make ${buy.newDishes} more ${if (buy.newDishes == 1) "dish" else "dishes"}.")
        },
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.shapes.large)
            .padding(16.dp),
    )
}

@Composable
private fun PendingCard(modifier: Modifier = Modifier) {
    Card(
        modifier.fillMaxWidth(),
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
private fun NoticeCard(text: String, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier.fillMaxWidth(),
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

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp).semantics { heading() },
    )
}

@Composable
private fun RecipeCard(match: RecipeMatch, onOpenRecipe: (String) -> Unit, modifier: Modifier = Modifier) {
    val foods = remember(match.recipe.id) { match.recipe.ingredients.map { it.name } }
    Card(
        onClick = { onOpenRecipe(match.recipe.id) },
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(68.dp).background(GrabPrepTheme.extra.panel, MaterialTheme.shapes.medium),
                contentAlignment = Alignment.Center,
            ) {
                DishPicture(match.recipe.title, match.recipe.meal, foods, size = 64.dp)
            }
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

internal fun hiddenRecipesText(hiddenCount: Int, noun: String = "recipes"): String =
    if (hiddenCount == 1) "1 more recipe in the full app" else "$hiddenCount more $noun in the full app"

internal fun unlockButtonText(price: String?): String =
    if (price == null) "Unlock all recipes" else "Unlock all recipes for $price"

/** "dishes you can make now", "breakfasts you can make now"... */
internal fun searchSummary(count: Int, query: String): String =
    if (count == 1) "1 recipe matches \"$query\"" else "$count recipes match \"$query\""

internal fun cookableText(count: Int, meal: MealChip): String =
    if (count == 1) "${meal.one} you can make now" else "${meal.many} you can make now"

internal fun summaryDetail(kitchenCount: Int, useUp: String?): String {
    val foods = if (kitchenCount == 1) "1 food" else "$kitchenCount foods"
    return if (useUp != null) "Using up $useUp, from $foods in your kitchen" else "From $foods in your kitchen"
}

internal fun noMatchesTitle(c: CookControls): String {
    val what = c.meal.many
    return when {
        c.useUp != null -> "No $what use up ${c.useUp} yet"
        c.quick -> "No quick $what match your kitchen yet"
        else -> "No $what match your kitchen yet"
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
        RecipesContent(
            RecipesUiState(
                kitchenFoods = listOf("eggs", "bread", "cheese", "tomatoes"),
                cookableNow = KitchenInsights.cookableNow(all),
                matches = limited.visible,
                hiddenCount = limited.hiddenCount,
                buyOneThing = BuyOneThing("butter", 3),
                price = "\$3.99",
            ),
        )
    }
}
