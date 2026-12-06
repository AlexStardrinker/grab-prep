package com.grabprep.app.ui.recipe

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.grabprep.app.GrabPrepApp
import com.grabprep.app.data.recipes.IngredientLine
import com.grabprep.app.data.recipes.RecipeDetail
import com.grabprep.app.ui.art.DishPicture
import com.grabprep.app.ui.art.FoodPicture
import com.grabprep.app.ui.components.BackBar
import com.grabprep.app.ui.theme.GrabPrepTheme
import kotlinx.coroutines.Dispatchers
import com.grabprep.matching.MealType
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipeDetailContent(detail: RecipeDetail, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .background(GrabPrepTheme.extra.panel, MaterialTheme.shapes.large)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                DishPicture(detail.title, detail.meal, detail.foods, size = 200.dp)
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
                facts(detail),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (detail.foods.isNotEmpty()) {
            item {
                FlowRow(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    detail.foods.forEach { food -> FoodChip(food) }
                }
            }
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
    }
}

private fun facts(detail: RecipeDetail): String {
    val meal = when (detail.meal) {
        MealType.BREAKFAST -> "Breakfast"
        MealType.MAIN -> "Main meal"
        MealType.SIDE -> "Side"
        MealType.SWEET -> "Sweet"
        MealType.DRINK -> "Drink"
        MealType.BASICS -> "Sauce or basic"
    }
    return listOfNotNull(detail.minutes?.let { "$it min" }, meal, "${detail.steps.size} steps").joinToString(" · ")
}

@Composable
private fun FoodChip(food: String) {
    Row(
        Modifier
            .background(GrabPrepTheme.extra.panel, MaterialTheme.shapes.small)
            .padding(start = 4.dp, end = 10.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FoodPicture(food, size = 28.dp)
        Text(food, style = MaterialTheme.typography.bodyMedium)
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

@Preview(showBackground = true)
@Composable
private fun RecipeDetailPreview() {
    GrabPrepTheme {
        RecipeDetailContent(
            RecipeDetail(
                id = "1",
                title = "Cheese omelette",
                minutes = 10,
                meal = MealType.BREAKFAST,
                foods = listOf("eggs", "cheese", "butter"),
                ingredients = listOf(IngredientLine("For the eggs", true), IngredientLine("2 eggs", false), IngredientLine("30 g cheese, grated", false)),
                steps = listOf("Beat the eggs.", "Cook in butter, add the cheese and fold."),
            ),
        )
    }
}
