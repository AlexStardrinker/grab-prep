package com.grabprep.app.ui.recipes

import androidx.activity.compose.LocalActivity
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Surface
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.annotation.PluralsRes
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import com.grabprep.app.BuildConfig
import com.grabprep.app.R
import com.grabprep.app.GrabPrepApp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.withFrameNanos
import com.grabprep.app.billing.FreeTier
import com.grabprep.app.billing.UnlockStatus
import com.grabprep.app.data.recipes.RecipeRows
import com.grabprep.app.data.recipes.SampleRecipes
import com.grabprep.app.i18n.FoodNames
import com.grabprep.app.i18n.LocalFoodNames
import com.grabprep.app.i18n.LocalRecipeTexts
import com.grabprep.app.i18n.Texts
import com.grabprep.app.i18n.rememberTexts
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.grabprep.app.ui.components.EmptyState
import com.grabprep.app.ui.art.DishPicture
import com.grabprep.app.ui.components.ScreenTitle
import com.grabprep.app.ui.components.SkeletonCard
import com.grabprep.app.ui.components.SkeletonRecipeList
import com.grabprep.app.ui.theme.GrabPrepTheme
import com.grabprep.matching.BuyOneThing
import com.grabprep.matching.KitchenInsights
import com.grabprep.matching.MealSlot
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
    viewModel.foodNames = LocalFoodNames.current
    viewModel.recipeTexts = LocalRecipeTexts.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val app = LocalContext.current.applicationContext as GrabPrepApp
    LaunchedEffect(state.loaded) {
        if (!state.loaded) return@LaunchedEffect
        // Wait for the list to be drawn, then let the rest of the recipes be read.
        withFrameNanos {}
        withFrameNanos {}
        app.firstRecipesShown()
    }
    LaunchedEffect(viewModel, lifecycle) {
        // Now, and again at the start of every minute, so an open app moves on to the next meal.
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                viewModel.checkTime()
                delay(60_000 - System.currentTimeMillis() % 60_000)
            }
        }
    }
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
    notice: Int? = null,
    actions: CookActions = CookActions(),
) {
    Column(modifier.fillMaxSize()) {
        ScreenTitle(stringResource(R.string.tab_cook)) {
            IconButton(onClick = actions.onOpenCredits) {
                Icon(painterResource(R.drawable.ic_settings), contentDescription = stringResource(R.string.settings_and_credits))
            }
        }
        // The search box is there from the first moment; what's typed applies once recipes are in.
        SearchField(actions.onSearch, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
        if (!state.loaded) {
            SkeletonRecipeList(Modifier.padding(top = 8.dp))
            return@Column
        }
        if (state.kitchenFoods.isEmpty() && !state.controls.searching) {
            EmptyState(
                icon = R.drawable.ic_kitchen,
                title = stringResource(R.string.kitchen_empty_title),
                body = stringResource(R.string.kitchen_empty_body),
                actionLabel = stringResource(R.string.add_food),
                onAction = actions.onGoToKitchen,
            )
            return@Column
        }
        RecipeList(state, notice, actions)
    }
}

@Composable
private fun RecipeList(state: RecipesUiState, notice: Int?, actions: CookActions) {
    val matches = state.matches
    val (ready, more) = matches.partition { it.readyToCook }
    val searching = state.controls.searching
    val t = rememberTexts()
    val names = LocalFoodNames.current
    // Set when a free user taps a recipe that needs the unlock, or the unlock button under the list.
    var offerUnlock by rememberSaveable { mutableStateOf(false) }
    val unlocked = state.unlockStatus == UnlockStatus.Unlocked
    if (offerUnlock && !unlocked) {
        UnlockDialog(state, actions, onDismiss = { offerUnlock = false })
    }
    val open: (String) -> Unit = { id -> if (id in state.locked) offerUnlock = true else actions.onOpenRecipe(id) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Nothing found yet only means "nothing" once every recipe is in.
        val stillLooking = !state.complete && matches.isEmpty() && state.hiddenCount == 0
        if (searching) {
            if (!stillLooking) item(key = "search-summary") {
                Text(
                    searchSummary(t, matches.size + state.notShownCount + state.hiddenCount, state.controls.query),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        } else {
            val daily = state.daily
            if (state.dailyPending) {
                // Holds the card's place, so it doesn't arrive above what is being looked at.
                item(key = "daily") { SkeletonCard(Modifier.padding(horizontal = 16.dp)) }
            } else if (daily != null) {
                item(key = "daily") {
                    DailyCard(
                        daily,
                        locked = !unlocked,
                        onClick = { if (unlocked) actions.onOpenRecipe(daily.match.recipe.id) else offerUnlock = true },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            item(key = "controls") {
                // Filters stacked on the left, the count card fills the rest of the width.
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilterRow(state, actions, Modifier.width(IntrinsicSize.Max).fillMaxHeight())
                    Summary(state, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
        if (notice != null) {
            item(key = "notice") { NoticeCard(stringResource(notice), actions.onDismissNotice, Modifier.padding(horizontal = 16.dp)) }
        }
        if (stillLooking) {
            item(key = "loading") { SkeletonRecipeList(rows = 3) }
        } else if (searching && matches.isEmpty() && state.hiddenCount == 0) {
            item(key = "empty-search") {
                EmptyState(
                    icon = R.drawable.ic_search,
                    title = stringResource(R.string.search_none_title, state.controls.query),
                    body = stringResource(R.string.search_none_body),
                )
            }
        } else if (matches.isEmpty() && state.hiddenCount == 0) {
            item(key = "empty") {
                EmptyState(
                    icon = R.drawable.ic_cook,
                    title = noMatchesTitle(t, names, state.controls),
                    body = stringResource(R.string.filter_none_body),
                    actionLabel = stringResource(if (state.controls != CookControls()) R.string.show_all_dinners else R.string.add_food),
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
            item(key = "header-ready") { SectionHeader(stringResource(R.string.header_ready)) }
            items(ready, key = { it.recipe.id }, contentType = { "recipe" }) { RecipeCard(it, it.recipe.id in state.locked, open, Modifier.padding(horizontal = 16.dp)) }
        }
        if (more.isNotEmpty()) {
            item(key = "header-more") { SectionHeader(stringResource(R.string.header_more)) }
            items(more, key = { it.recipe.id }, contentType = { "recipe" }) { RecipeCard(it, it.recipe.id in state.locked, open, Modifier.padding(horizontal = 16.dp)) }
        }
        if (state.notShownCount > 0) {
            item(key = "show-more") {
                OutlinedButton(
                    onClick = actions.onShowMore,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) { Text(pluralStringResource(state.controls.showMoreText, state.notShownCount, state.notShownCount)) }
            }
        }
        if (state.unlockStatus == UnlockStatus.Pending) {
            item(key = "pending") { PendingCard(Modifier.padding(horizontal = 16.dp)) }
        } else if (state.hiddenCount > 0) {
            item(key = "unlock") {
                UnlockCard(hiddenRecipesText(t, state.hiddenCount, state.controls.hiddenText), state.price, { offerUnlock = true }, actions.onRestore, Modifier.padding(horizontal = 16.dp))
            }
        }
        state.buyOneThing?.let { buy ->
            item(key = "buy-one") { BuyOneThingCard(buy, Modifier.padding(horizontal = 16.dp)) }
        }
        if (state.testUnlocked) {
            item(key = "reset-test") {
                TextButton(onClick = actions.onResetTestUnlock, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(stringResource(R.string.test_unlock_off))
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
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = if (text.isNotEmpty()) {
            {
                IconButton(onClick = {
                    text = ""
                    onSearch("")
                    focus.clearFocus()
                }) { Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.search_clear)) }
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

/** "Meal of the day": a bigger card above the list, with the dish picked for this time of day. */
@Composable
private fun DailyCard(daily: DailyDish, locked: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val match = daily.match
    val foods = remember(match.recipe.id) { match.recipe.ingredients.map { it.name } }
    val t = rememberTexts()
    val names = LocalFoodNames.current
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Row(
            Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(dailyLabel(t, daily.slot), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(LocalRecipeTexts.current.title(match.recipe), style = MaterialTheme.typography.titleLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Text(statusText(t, names, match), style = MaterialTheme.typography.labelLarge)
                val facts = factsText(t, match.recipe)
                if (facts.isNotEmpty()) Text(facts, style = MaterialTheme.typography.bodyMedium)
                if (locked) {
                    Text(
                        stringResource(R.string.locked_recipe),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Box(
                Modifier.size(96.dp).background(GrabPrepTheme.extra.panel, MaterialTheme.shapes.large),
                contentAlignment = Alignment.Center,
            ) {
                DishPicture(match.recipe.title, match.recipe.meal, foods, size = 88.dp)
            }
        }
    }
}

/** The unlock offer shown when a free user taps a locked recipe or the unlock button. */
@Composable
private fun UnlockDialog(state: RecipesUiState, actions: CookActions, onDismiss: () -> Unit) {
    val pending = state.unlockStatus == UnlockStatus.Pending
    // Google Play gives the price in the user's currency. Test builds aren't from Play, so they show the planned one.
    val price = state.price ?: "\$3.99".takeIf { BuildConfig.TEST_UNLOCK }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = AlertDialogDefaults.containerColor,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.locked_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    stringResource(if (pending) R.string.pending_body else R.string.locked_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
                if (!pending) {
                    price?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 16.dp),
                        )
                    }
                    Text(
                        stringResource(R.string.locked_terms),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = if (price == null) 16.dp else 4.dp),
                    )
                }
                Button(
                    onClick = {
                        onDismiss()
                        if (!pending) actions.onBuy()
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp).heightIn(min = 52.dp),
                ) { Text(stringResource(if (pending) R.string.ok else R.string.unlock_button)) }
                if (!pending) {
                    TextButton(onClick = { onDismiss(); actions.onRestore() }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        Text(stringResource(R.string.restore_short), textAlign = TextAlign.Center)
                    }
                    TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.not_now), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** "24 dishes you can make now, from 17 foods in your kitchen." */
@Composable
private fun Summary(state: RecipesUiState, modifier: Modifier = Modifier) {
    val extra = GrabPrepTheme.extra
    val t = rememberTexts()
    val names = LocalFoodNames.current
    Column(
        modifier
            .background(extra.panel, MaterialTheme.shapes.large)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)) {
                    append(state.cookableNow.toString())
                }
                append("\n")
                append(cookableText(t, state.cookableNow, state.controls.meal))
            },
            style = MaterialTheme.typography.titleMedium,
            color = extra.onPanel,
        )
        Text(
            summaryDetail(t, state.kitchenFoods.size, state.controls.useUp?.let(names::show)),
            style = MaterialTheme.typography.bodyMedium,
            color = extra.onPanel.copy(alpha = 0.75f),
        )
    }
}

@Composable
private fun FilterRow(state: RecipesUiState, actions: CookActions, modifier: Modifier = Modifier) {
    val c = state.controls
    val names = LocalFoodNames.current
    val useUp = c.useUp?.let(names::show)
    var useUpOpen by remember { mutableStateOf(false) }
    var mealOpen by remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
    // Gaps match the 10dp between cards; when the count card is taller the chips grow to meet its top and bottom.
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.fillMaxWidth().weight(1f).heightIn(min = 36.dp)) {
            FilterChip(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                selected = true,
                onClick = { mealOpen = true },
                label = { Text(stringResource(c.meal.label)) },
                trailingIcon = {
                    Icon(painterResource(R.drawable.ic_arrow_down), contentDescription = null, modifier = Modifier.size(28.dp))
                },
            )
            DropdownMenu(expanded = mealOpen, onDismissRequest = { mealOpen = false }) {
                MealChip.entries.forEach { chip ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(chip.label),
                                fontWeight = if (chip == c.meal) FontWeight.ExtraBold else null,
                                color = if (chip == c.meal) MaterialTheme.colorScheme.primary else Color.Unspecified,
                            )
                        },
                        modifier = Modifier.semantics { selected = chip == c.meal },
                        onClick = {
                            mealOpen = false
                            actions.onSelectMeal(chip)
                        },
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f).heightIn(min = 36.dp)) {
            FilterChip(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                selected = c.useUp != null,
                onClick = { if (c.useUp != null) actions.onUseUp(null) else useUpOpen = true },
                label = { Text(if (useUp != null) stringResource(R.string.use_up_on, useUp) else stringResource(R.string.use_up_off)) },
                trailingIcon = if (useUp != null) {
                    { Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.use_up_stop, useUp)) }
                } else {
                    null
                },
            )
            DropdownMenu(expanded = useUpOpen, onDismissRequest = { useUpOpen = false }) {
                Text(
                    stringResource(R.string.use_up_pick),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                state.kitchenFoods.forEach { food ->
                    DropdownMenuItem(
                        text = { Text(names.show(food)) },
                        onClick = {
                            useUpOpen = false
                            actions.onUseUp(food)
                        },
                    )
                }
            }
        }
        FilterChip(
            modifier = Modifier.fillMaxWidth().weight(1f).heightIn(min = 36.dp),
            selected = c.quick,
            onClick = actions.onToggleQuick,
            label = { Text(stringResource(R.string.filter_quick, RecipesViewModel.QUICK_MINUTES)) },
        )
    }
    }
}

@Composable
private fun UnlockCard(
    title: String,
    price: String?,
    onOffer: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.unlock_body, price ?: stringResource(R.string.unlock_one_payment)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onOffer, modifier = Modifier.fillMaxWidth()) { Text(unlockButtonText(rememberTexts(), price)) }
            TextButton(onClick = onRestore, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.restore))
            }
        }
    }
}

@Composable
private fun BuyOneThingCard(buy: BuyOneThing, modifier: Modifier = Modifier) {
    val food = LocalFoodNames.current.show(buy.food)
    val sentence = pluralStringResource(R.plurals.buy_one_thing, buy.newDishes, food, buy.newDishes)
    Text(
        buildAnnotatedString {
            // The food name is bold, wherever the language puts it in the sentence.
            val at = sentence.indexOf(food)
            append(sentence)
            if (at >= 0) addStyle(SpanStyle(fontWeight = FontWeight.Bold), at, at + food.length)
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
            stringResource(R.string.pending_body),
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
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) }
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
private fun RecipeCard(match: RecipeMatch, locked: Boolean, onOpenRecipe: (String) -> Unit, modifier: Modifier = Modifier) {
    val foods = remember(match.recipe.id) { match.recipe.ingredients.map { it.name } }
    val t = rememberTexts()
    val names = LocalFoodNames.current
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
                Text(LocalRecipeTexts.current.title(match.recipe), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = if (match.missing.isEmpty()) GrabPrepTheme.extra.have else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            ),
                        ) { append(statusText(t, names, match)) }
                        val facts = factsText(t, match.recipe)
                        if (facts.isNotEmpty()) append("  ·  $facts")
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    usesText(t, names, match),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (locked) {
                    Text(
                        stringResource(R.string.locked_recipe),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

internal fun hiddenRecipesText(t: Texts, hiddenCount: Int, @PluralsRes text: Int = R.plurals.hidden_recipes): String =
    t.plural(text, hiddenCount, hiddenCount)

internal fun unlockButtonText(t: Texts, price: String?): String =
    if (price == null) t.get(R.string.unlock_button) else t.get(R.string.unlock_button_price, price)

internal fun searchSummary(t: Texts, count: Int, query: String): String = t.plural(R.plurals.search_summary, count, count, query)

internal fun dailyLabel(t: Texts, slot: MealSlot): String = t.get(
    when (slot) {
        MealSlot.BREAKFAST -> R.string.daily_breakfast
        MealSlot.LUNCH -> R.string.daily_lunch
        MealSlot.SWEET -> R.string.daily_sweet
        MealSlot.DINNER -> R.string.daily_dinner
    },
)

/** "dishes you can make now", "breakfasts you can make now"... (after the big number). */
internal fun cookableText(t: Texts, count: Int, meal: MealChip): String = t.plural(meal.cookable, count)

/** [useUp] is the food's name as shown. */
internal fun summaryDetail(t: Texts, kitchenCount: Int, useUp: String?): String =
    if (useUp != null) t.plural(R.plurals.summary_detail_use_up, kitchenCount, kitchenCount, useUp)
    else t.plural(R.plurals.summary_detail, kitchenCount, kitchenCount)

internal fun noMatchesTitle(t: Texts, names: FoodNames, c: CookControls): String = when {
    c.useUp != null -> t.get(c.meal.noneUseUp, names.show(c.useUp))
    c.quick -> t.get(c.meal.noneQuick)
    else -> t.get(c.meal.none)
}

/** "You have everything", "Needs butter", or "Needs 3 more". */
internal fun statusText(t: Texts, names: FoodNames, match: RecipeMatch): String = when (match.missing.size) {
    0 -> t.get(R.string.status_all)
    1 -> t.get(R.string.status_needs, names.show(match.missing.first()))
    else -> t.plural(R.plurals.status_needs_more, match.missing.size)
}

/** "25 min · 6 steps"; parts the recipe doesn't state are left out. */
internal fun factsText(t: Texts, recipe: Recipe): String = listOfNotNull(
    recipe.minutes?.let { RecipeRows.durationText(t, it) },
    recipe.stepCount.takeIf { it > 0 }?.let { t.plural(R.plurals.steps_count, it) },
).joinToString(" · ")

internal fun usesText(t: Texts, names: FoodNames, match: RecipeMatch): String =
    t.get(R.string.uses, names.showAll(match.used).joinToString(t.get(R.string.list_separator)))

@Preview(showBackground = true)
@Composable
internal fun RecipesContentPreview(meal: MealChip = MealChip.Dinner) {
    GrabPrepTheme {
        val all = RecipeMatcher(SampleRecipes.all).rank(listOf("eggs", "bread", "cheese", "tomatoes"))
        val limited = FreeTier.limit(all, FreeTier.picks(all).values.flatten(), unlocked = false) { it.recipe.id }
        RecipesContent(
            RecipesUiState(
                kitchenFoods = listOf("eggs", "bread", "cheese", "tomatoes"),
                cookableNow = KitchenInsights.cookableNow(all),
                matches = limited.visible,
                hiddenCount = limited.hiddenCount,
                buyOneThing = BuyOneThing("butter", 3),
                price = "\$3.99",
                controls = CookControls(meal = meal),
            ),
        )
    }
}
