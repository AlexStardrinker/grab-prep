package com.grabprep.app.ui.pantry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.grabprep.app.data.PantryItem
import com.grabprep.app.ui.components.ScreenTitle
import com.grabprep.app.ui.theme.GrabPrepTheme

@Composable
fun PantryScreen(
    modifier: Modifier = Modifier,
    viewModel: PantryViewModel = viewModel(factory = PantryViewModel.Factory),
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val quickPicks by viewModel.quickPicks.collectAsStateWithLifecycle()
    PantryContent(
        items = items,
        quickPicks = quickPicks,
        suggestionsFor = viewModel::suggestions,
        onAdd = viewModel::add,
        onRemove = viewModel::remove,
        modifier = modifier,
    )
}

@Composable
fun PantryContent(
    items: List<PantryItem>,
    quickPicks: List<String>,
    suggestionsFor: (String) -> List<String>,
    onAdd: (String) -> Unit,
    onRemove: (PantryItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var newName by rememberSaveable { mutableStateOf("") }
    val add = { name: String ->
        if (name.isNotBlank()) {
            onAdd(name)
            newName = ""
        }
    }
    val suggestions = suggestionsFor(newName)

    Column(modifier.fillMaxSize()) {
        ScreenTitle("My kitchen")
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text("Add a food") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add(newName) }),
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { add(newName) }, enabled = newName.isNotBlank()) { Text("Add") }
        }

        // While typing: matching foods. Otherwise: common foods to add with one tap.
        val chips = if (newName.isBlank()) quickPicks else suggestions
        if (chips.isNotEmpty()) {
            if (newName.isBlank()) {
                Text(
                    "Quick add",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp),
                )
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(chips, key = { it }) { name ->
                    SuggestionChip(onClick = { add(name) }, label = { Text("+ $name") })
                }
            }
        }

        if (items.isEmpty()) {
            Text(
                "Nothing here yet. Add the food you have at home.",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            LazyColumn {
                items(items, key = { it.id }) { item ->
                    ListItem(
                        trailingContent = {
                            TextButton(onClick = { onRemove(item) }) { Text("Remove") }
                        },
                    ) {
                        Text(item.name)
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PantryContentPreview() {
    GrabPrepTheme {
        PantryContent(
            items = listOf(PantryItem(1, "Eggs"), PantryItem(2, "Spinach"), PantryItem(3, "Rice")),
            quickPicks = listOf("onion", "garlic", "tomatoes", "cheese"),
            suggestionsFor = { emptyList() },
            onAdd = {},
            onRemove = {},
        )
    }
}
