package com.grabprep.app.ui.pantry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.grabprep.app.ui.theme.GrabPrepTheme

@Composable
fun PantryScreen(viewModel: PantryViewModel = viewModel(factory = PantryViewModel.Factory)) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    PantryContent(items = items, onAdd = viewModel::add, onRemove = viewModel::remove)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantryContent(
    items: List<PantryItem>,
    onAdd: (String) -> Unit,
    onRemove: (PantryItem) -> Unit,
) {
    var newName by rememberSaveable { mutableStateOf("") }
    val submit = {
        if (newName.isNotBlank()) {
            onAdd(newName)
            newName = ""
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("What's in your kitchen?") }) }) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Add a food") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = submit, enabled = newName.isNotBlank()) { Text("Add") }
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
                            headlineContent = { Text(item.name) },
                            trailingContent = {
                                TextButton(onClick = { onRemove(item) }) { Text("Remove") }
                            },
                        )
                        HorizontalDivider()
                    }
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
            onAdd = {},
            onRemove = {},
        )
    }
}
