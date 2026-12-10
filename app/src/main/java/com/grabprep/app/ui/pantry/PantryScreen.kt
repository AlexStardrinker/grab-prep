package com.grabprep.app.ui.pantry

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.material3.Surface
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.grabprep.app.R
import com.grabprep.app.data.AvoidedFood
import com.grabprep.app.data.PantryItem
import com.grabprep.app.i18n.LocalFoodNames
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes
import com.grabprep.app.ui.art.FoodPicture
import com.grabprep.app.ui.components.ScreenTitle
import com.grabprep.app.ui.theme.GrabPrepTheme
import com.grabprep.matching.Shelf
import com.grabprep.matching.Shelves

/** Everything the user can do in My kitchen. */
data class KitchenActions(
    val suggestionsFor: (String) -> List<String> = { emptyList() },
    val avoidSuggestionsFor: (String) -> List<String> = { emptyList() },
    val onAdd: (String) -> Unit = {},
    val onAddAll: (Collection<String>) -> Unit = {},
    val onRemove: (PantryItem) -> Unit = {},
    val onToggleRanOut: (PantryItem) -> Unit = {},
    val onAvoid: (String) -> Unit = {},
    val onStopAvoiding: (AvoidedFood) -> Unit = {},
)

@Composable
fun PantryScreen(
    modifier: Modifier = Modifier,
    viewModel: PantryViewModel = viewModel(factory = PantryViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val quickPicks by viewModel.quickPicks.collectAsStateWithLifecycle()
    val actions = remember(viewModel) {
        KitchenActions(
            suggestionsFor = viewModel::suggestions,
            avoidSuggestionsFor = viewModel::avoidSuggestions,
            onAdd = viewModel::add,
            onAddAll = viewModel::addAll,
            onRemove = viewModel::remove,
            onToggleRanOut = viewModel::toggleRanOut,
            onAvoid = viewModel::avoid,
            onStopAvoiding = viewModel::stopAvoiding,
        )
    }
    PantryContent(state, quickPicks, actions, modifier)
}

@Composable
fun PantryContent(
    state: KitchenUiState,
    quickPicks: List<String>,
    actions: KitchenActions,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val add = { name: String ->
        if (name.isNotBlank()) {
            actions.onAdd(name)
            query = ""
        }
    }
    var focused by remember { mutableStateOf(false) }
    val names = LocalFoodNames.current
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item(key = "title") { ScreenTitle(stringResource(R.string.tab_kitchen)) }
        item(key = "add") {
            FoodSearchField(
                query = query,
                onQueryChange = { query = it },
                label = stringResource(R.string.kitchen_add_label),
                suggestionsFor = actions.suggestionsFor,
                onPick = add,
                onFocusChange = { focused = it },
                state = state,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        // Common foods to add with one tap, until the search is in use.
        if (!focused && quickPicks.isNotEmpty() && !state.isEmpty) {
            item(key = "chips") {
                Column {
                    SmallLabel(stringResource(R.string.kitchen_common), Modifier.padding(start = 16.dp, top = 12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(quickPicks, key = { it }) { name ->
                            SuggestionChip(onClick = { add(name) }, label = { Text(stringResource(R.string.kitchen_chip_add, names.show(name))) })
                        }
                    }
                }
            }
        }
        if (!state.loaded) return@LazyColumn
        if (state.isEmpty) {
            item(key = "setup") { QuickSetup(onAddAll = actions.onAddAll, modifier = Modifier.padding(16.dp)) }
        } else {
            Shelf.entries.forEach { shelf ->
                val foods = state.shelves[shelf].orEmpty()
                if (foods.isNotEmpty()) {
                    item(key = "shelf-${shelf.name}") {
                        ShelfRow(shelf, foods, actions, Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp))
                    }
                }
            }
            item(key = "hint") { RanOutHint(Modifier.padding(16.dp)) }
        }
        item(key = "avoid") {
            AvoidSection(state.avoided, actions, Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp))
        }
    }
}

/** The foods matching the search, in a scrolling panel under the field; tap one to add it. */
@Composable
private fun FoodDropdown(foods: List<String>, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    val names = LocalFoodNames.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 3.dp,
        shadowElevation = 4.dp,
    ) {
        LazyColumn(Modifier.heightIn(max = 280.dp)) {
            items(foods, key = { it }) { food ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onPick(food) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FoodPicture(food, size = 32.dp)
                    Text(names.show(food), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

/**
 * A search field with no Add button: tapping it opens a dropdown of every food (A to Z), typing
 * narrows it to the closest matches, tapping a food picks it. [state] makes the list refresh
 * when the kitchen or avoid list changes.
 */
@Composable
private fun FoodSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    label: String,
    suggestionsFor: (String) -> List<String>,
    onPick: (String) -> Unit,
    state: Any?,
    modifier: Modifier = Modifier,
    onFocusChange: (Boolean) -> Unit = {},
) {
    var focused by remember { mutableStateOf(false) }
    val names = LocalFoodNames.current
    val suggestions = remember(query, state, focused) {
        if (!focused) emptyList()
        else suggestionsFor(query).let { found ->
            if (query.isBlank()) found.sortedBy { names.show(it).lowercase() } else found
        }
    }
    // Scroll so the whole dropdown shows above the keyboard (the avoid field sits at the bottom).
    val bringIntoView = remember { BringIntoViewRequester() }
    val open = focused && suggestions.isNotEmpty()
    LaunchedEffect(open, query) {
        if (open) {
            delay(250)
            bringIntoView.bringIntoView()
        }
    }
    Column(modifier.bringIntoViewRequester(bringIntoView)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text(label) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onPick(suggestions.firstOrNull() ?: query) }),
            modifier = Modifier.fillMaxWidth().onFocusChanged {
                focused = it.isFocused
                onFocusChange(it.isFocused)
            },
        )
        if (focused && suggestions.isNotEmpty()) {
            FoodDropdown(suggestions, onPick = onPick, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun SmallLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(bottom = 8.dp).semantics { heading() },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShelfRow(shelf: Shelf, foods: List<PantryItem>, actions: KitchenActions, modifier: Modifier = Modifier) {
    Column(modifier) {
        SmallLabel(stringResource(shelfLabel(shelf)))
        // As many equal-width columns as fit; the tiles stretch to use the whole width.
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val gap = 8.dp
            val columns = maxOf(1, ((maxWidth + gap) / (MagnetMinWidth + gap)).toInt())
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                foods.chunked(columns).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        row.forEach { item -> Magnet(item, actions, Modifier.weight(1f)) }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** Narrowest a food tile gets; wide enough for a word like "asparagus" in one piece. */
private val MagnetMinWidth = 96.dp

/** A food as a fridge magnet: its picture and name; tap = ran out / back in, hold = more. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Magnet(item: PantryItem, actions: KitchenActions, modifier: Modifier = Modifier) {
    var menuOpen by remember { mutableStateOf(false) }
    val name = LocalFoodNames.current.show(item.name)
    val addBack = stringResource(R.string.magnet_add_back)
    val markRanOut = stringResource(R.string.magnet_mark_ran_out)
    val more = stringResource(R.string.magnet_more)
    val ranOut = stringResource(R.string.magnet_ran_out)
    val inKitchen = stringResource(R.string.magnet_in_kitchen)
    val outline = MaterialTheme.colorScheme.outline
    val shape = MaterialTheme.shapes.medium
    Box(modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (item.ranOut) {
                        Modifier.drawBehind {
                            drawRoundRect(
                                color = outline,
                                cornerRadius = CornerRadius(12.dp.toPx()),
                                style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                            )
                        }
                    } else {
                        Modifier.background(GrabPrepTheme.extra.panel, shape)
                    },
                )
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = if (item.ranOut) addBack else markRanOut,
                    onLongClickLabel = more,
                    onLongClick = { menuOpen = true },
                    onClick = { actions.onToggleRanOut(item) },
                )
                .semantics(mergeDescendants = true) { stateDescription = if (item.ranOut) ranOut else inKitchen }
                .padding(horizontal = 4.dp, vertical = 8.dp),
        ) {
            FoodPicture(item.name, size = 52.dp, alpha = if (item.ranOut) 0.4f else 1f)
            Text(
                name,
                style = MaterialTheme.typography.labelMedium,
                color = if (item.ranOut) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (item.ranOut) TextDecoration.LineThrough else null,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(if (item.ranOut) addBack else ranOut) },
                onClick = {
                    menuOpen = false
                    actions.onToggleRanOut(item)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.magnet_remove)) },
                onClick = {
                    menuOpen = false
                    actions.onRemove(item)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.magnet_avoid)) },
                onClick = {
                    menuOpen = false
                    actions.onAvoid(item.name)
                    actions.onRemove(item)
                },
            )
        }
    }
}


@Composable
private fun RanOutHint(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.kitchen_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = GrabPrepTheme.extra.onPanel,
        modifier = modifier
            .fillMaxWidth()
            .background(GrabPrepTheme.extra.panel, MaterialTheme.shapes.large)
            .padding(16.dp),
    )
}

/** First launch: tick what you usually have, then add it all in one go. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickSetup(onAddAll: (Collection<String>) -> Unit, modifier: Modifier = Modifier) {
    val picked = remember { mutableStateListOf<String>() }
    val names = LocalFoodNames.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.setup_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Text(
            stringResource(R.string.setup_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Shelves.quickSetup.forEach { (shelf, foods) ->
            Column {
                SmallLabel(stringResource(shelfLabel(shelf)))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    foods.forEach { food ->
                        val selected = food in picked
                        FilterChip(
                            selected = selected,
                            onClick = { if (selected) picked.remove(food) else picked.add(food) },
                            label = { Text(names.show(food)) },
                        )
                    }
                }
            }
        }
        Button(
            onClick = { onAddAll(picked.toList()) },
            enabled = picked.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                if (picked.isEmpty()) stringResource(R.string.setup_none)
                else pluralStringResource(R.plurals.setup_add, picked.size, picked.size),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AvoidSection(avoided: List<AvoidedFood>, actions: KitchenActions, modifier: Modifier = Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    val names = LocalFoodNames.current
    val submit = { name: String ->
        if (name.isNotBlank()) {
            actions.onAvoid(name)
            query = ""
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.avoid_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Text(
            stringResource(R.string.avoid_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (avoided.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                avoided.forEach { food ->
                    InputChip(
                        selected = false,
                        onClick = { actions.onStopAvoiding(food) },
                        label = { Text(names.show(food.name)) },
                        trailingIcon = {
                            Icon(
                                painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.avoid_stop, names.show(food.name)),
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }
        }
        FoodSearchField(
            query = query,
            onQueryChange = { query = it },
            label = stringResource(R.string.avoid_add_label),
            suggestionsFor = actions.avoidSuggestionsFor,
            onPick = submit,
            state = avoided,
        )
    }
}

/** The heading for a shelf of My kitchen. */
@StringRes
fun shelfLabel(shelf: Shelf): Int = when (shelf) {
    Shelf.FRIDGE -> R.string.shelf_fridge
    Shelf.CUPBOARD -> R.string.shelf_cupboard
    Shelf.SPICES -> R.string.shelf_spices
}

@Preview(showBackground = true)
@Composable
internal fun PantryContentPreview() {
    GrabPrepTheme {
        val items = listOf(
            PantryItem(1, "eggs"), PantryItem(2, "spinach"), PantryItem(3, "feta"), PantryItem(4, "milk", ranOut = true),
            PantryItem(5, "rice"), PantryItem(6, "onion"), PantryItem(7, "paprika"),
        )
        PantryContent(
            state = KitchenUiState(
                loaded = true,
                shelves = Shelf.entries.associateWith { s -> items.filter { Shelves.of(it.name) == s } },
                avoided = listOf(AvoidedFood(1, "peanuts")),
            ),
            quickPicks = listOf("garlic", "tomatoes", "cheese"),
            actions = KitchenActions(),
        )
    }
}
