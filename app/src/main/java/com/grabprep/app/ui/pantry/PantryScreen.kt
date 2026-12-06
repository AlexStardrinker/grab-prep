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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.grabprep.app.R
import com.grabprep.app.data.AvoidedFood
import com.grabprep.app.data.PantryItem
import com.grabprep.app.ui.components.ScreenTitle
import com.grabprep.app.ui.theme.GrabPrepTheme
import com.grabprep.app.ui.theme.Palette
import com.grabprep.app.ui.theme.plateColor
import com.grabprep.matching.FoodGroups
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
    val suggestions = actions.suggestionsFor(query)

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item(key = "title") { ScreenTitle("My kitchen") }
        item(key = "add") {
            AddField(
                value = query,
                onValueChange = { query = it },
                label = "Add food, like \"spinach\"",
                onSubmit = { add(query) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        // While typing: matching foods. Otherwise: common foods to add with one tap.
        val chips = if (query.isBlank()) quickPicks else suggestions
        if (chips.isNotEmpty() && !(query.isBlank() && state.isEmpty)) {
            item(key = "chips") {
                Column {
                    if (query.isBlank()) SmallLabel("Also in many kitchens", Modifier.padding(start = 16.dp, top = 12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(chips, key = { it }) { name ->
                            SuggestionChip(onClick = { add(name) }, label = { Text("+ $name") })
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

@Composable
private fun AddField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier.weight(1f),
        )
        Button(onClick = onSubmit, enabled = value.isNotBlank()) { Text("Add") }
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
        SmallLabel(shelf.label)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            foods.forEach { item -> Magnet(item, actions) }
        }
    }
}

/** A food as a fridge magnet: coloured by its food group; tap = ran out / back in, hold = more. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Magnet(item: PantryItem, actions: KitchenActions) {
    var menuOpen by remember { mutableStateOf(false) }
    val fill = FoodGroups.of(item.name).plateColor()
    val ink = readableInkOn(fill)
    val outline = MaterialTheme.colorScheme.outline
    val shape = MaterialTheme.shapes.small
    Box {
        Text(
            item.name,
            style = MaterialTheme.typography.labelLarge,
            color = if (item.ranOut) MaterialTheme.colorScheme.onSurfaceVariant else ink,
            textDecoration = if (item.ranOut) TextDecoration.LineThrough else null,
            modifier = Modifier
                .heightIn(min = 40.dp)
                .then(
                    if (item.ranOut) {
                        Modifier.drawBehind {
                            drawRoundRect(
                                color = outline,
                                cornerRadius = CornerRadius(10.dp.toPx()),
                                style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                            )
                        }
                    } else {
                        Modifier.background(fill, shape)
                    },
                )
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = if (item.ranOut) "Add back" else "Mark as ran out",
                    onLongClickLabel = "More options",
                    onLongClick = { menuOpen = true },
                    onClick = { actions.onToggleRanOut(item) },
                )
                .semantics { stateDescription = if (item.ranOut) "Ran out" else "In your kitchen" }
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(if (item.ranOut) "Add back" else "Ran out") },
                onClick = {
                    menuOpen = false
                    actions.onToggleRanOut(item)
                },
            )
            DropdownMenuItem(
                text = { Text("Remove from kitchen") },
                onClick = {
                    menuOpen = false
                    actions.onRemove(item)
                },
            )
            DropdownMenuItem(
                text = { Text("Never show recipes with it") },
                onClick = {
                    menuOpen = false
                    actions.onAvoid(item.name)
                    actions.onRemove(item)
                },
            )
        }
    }
}

/** Dark ink or white, whichever reads better on the magnet colour. */
private fun readableInkOn(fill: Color): Color {
    fun contrast(a: Color, b: Color): Float {
        val la = a.luminance() + 0.05f
        val lb = b.luminance() + 0.05f
        return maxOf(la, lb) / minOf(la, lb)
    }
    return if (contrast(Palette.Aubergine, fill) >= contrast(Color.White, fill)) Palette.Aubergine else Color.White
}

@Composable
private fun RanOutHint(modifier: Modifier = Modifier) {
    Text(
        "Tap a magnet when you run out. It stays on the door, crossed out, so adding it back is one tap. " +
            "Hold a magnet to remove it.",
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
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Quick setup", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Text(
            "Tick what you usually have at home. You can change it any time.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Shelves.quickSetup.forEach { (shelf, foods) ->
            Column {
                SmallLabel(shelf.label)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    foods.forEach { food ->
                        val selected = food in picked
                        FilterChip(
                            selected = selected,
                            onClick = { if (selected) picked.remove(food) else picked.add(food) },
                            label = { Text(food) },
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
                when (picked.size) {
                    0 -> "Tick a few foods"
                    1 -> "Add 1 food"
                    else -> "Add ${picked.size} foods"
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AvoidSection(avoided: List<AvoidedFood>, actions: KitchenActions, modifier: Modifier = Modifier) {
    var query by rememberSaveable { mutableStateOf("") }
    val submit = { name: String ->
        if (name.isNotBlank()) {
            actions.onAvoid(name)
            query = ""
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Foods I avoid", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Text(
            "Recipes with these never show up, not even as a garnish.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (avoided.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                avoided.forEach { food ->
                    InputChip(
                        selected = false,
                        onClick = { actions.onStopAvoiding(food) },
                        label = { Text(food.name) },
                        trailingIcon = {
                            Icon(
                                painterResource(R.drawable.ic_close),
                                contentDescription = "Stop avoiding ${food.name}",
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }
        }
        AddField(value = query, onValueChange = { query = it }, label = "Add a food to avoid", onSubmit = { submit(query) })
        val suggestions = actions.avoidSuggestionsFor(query)
        if (query.isNotBlank() && suggestions.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(suggestions, key = { it }) { name ->
                    SuggestionChip(onClick = { submit(name) }, label = { Text(name) })
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PantryContentPreview() {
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
