package com.grabprep.app.ui.recipe

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grabprep.app.GrabPrepApp
import com.grabprep.app.R
import com.grabprep.app.data.recipes.IngredientLine
import com.grabprep.app.data.recipes.RecipeCatalog
import com.grabprep.app.data.recipes.RecipeDetail
import com.grabprep.app.i18n.LocalFoodNames
import com.grabprep.app.i18n.LocalRecipeTexts
import com.grabprep.app.i18n.Texts
import com.grabprep.app.i18n.rememberTexts
import androidx.compose.ui.res.stringResource
import com.grabprep.app.ui.art.ArtResources
import com.grabprep.app.ui.art.DishPicture
import com.grabprep.app.ui.art.FoodPicture
import com.grabprep.app.ui.components.BackBar
import com.grabprep.app.ui.theme.GrabPrepTheme
import com.grabprep.matching.Swaps
import kotlinx.coroutines.Dispatchers
import com.grabprep.matching.MealType
import kotlinx.coroutines.withContext

private sealed interface DetailState {
    data object Loading : DetailState
    data object NotFound : DetailState
    data class Loaded(val detail: RecipeDetail) : DetailState
}

/** One line of "You have 6 of 7". */
data class FoodCheck(val food: String, val status: Status, val swap: String? = null, val swapInKitchen: Boolean = false) {
    enum class Status { Have, Missing, Staple, Optional }
}

@Composable
fun RecipeDetailScreen(
    recipeId: String,
    onBack: () -> Unit,
    onStartCooking: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val app = LocalContext.current.applicationContext as GrabPrepApp
    val recipeTexts = LocalRecipeTexts.current
    val state by produceState<DetailState>(DetailState.Loading, recipeId, recipeTexts) {
        value = withContext(Dispatchers.IO) {
            app.bundledRecipes.detail(recipeId)?.let {
                val description = app.bundledRecipes.description(recipeId, recipeTexts.language)
                DetailState.Loaded(recipeTexts.detail(it).copy(description = description))
            } ?: DetailState.NotFound
        }
    }
    val catalog by produceState<RecipeCatalog?>(null) {
        value = app.recipeCatalog.await()
    }
    val items by app.pantryRepository.items.collectAsStateWithLifecycle(initialValue = emptyList())
    val saved by app.savedRecipes.ids.collectAsStateWithLifecycle()
    val isSaved = recipeId in saved

    val checks: List<FoodCheck>? = remember(catalog, items, recipeId) {
        val c = catalog ?: return@remember null
        val kitchen = items.filterNot { it.ranOut }.map { it.name }
        val match = c.matcher.matchOne(recipeId, kitchen) ?: return@remember null
        val recipe = c.byId[recipeId] ?: return@remember null
        val optionalMissing = recipe.ingredients
            .filter { it.optional && it.name !in match.used }
            .map { it.name }
        match.used.map { FoodCheck(it, FoodCheck.Status.Have) } +
            match.missing.map { food ->
                val swap = Swaps.suggest(food, kitchen, c.matcher.foodNormalizer)
                FoodCheck(food, FoodCheck.Status.Missing, swap?.food, swap?.youHaveIt == true)
            } +
            match.staples.map { FoodCheck(it, FoodCheck.Status.Staple) } +
            optionalMissing.map { FoodCheck(it, FoodCheck.Status.Optional) }
    }

    val stepFoods: List<List<String>>? = remember(catalog, state) {
        val detail = (state as? DetailState.Loaded)?.detail ?: return@remember null
        catalog?.stepFoodsOf(detail) { it in ArtResources.foods }
    }

    Column(modifier) {
        BackBar(onBack = onBack) {
            IconButton(onClick = { app.savedRecipes.toggle(recipeId) }) {
                Icon(
                    painterResource(if (isSaved) R.drawable.ic_heart else R.drawable.ic_heart_outline),
                    contentDescription = stringResource(if (isSaved) R.string.recipe_unsave else R.string.recipe_save),
                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        when (val s = state) {
            DetailState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            DetailState.NotFound -> Text(stringResource(R.string.recipe_not_found), Modifier.padding(16.dp))
            is DetailState.Loaded -> {
                RecipeDetailContent(s.detail, checks, Modifier.weight(1f), stepFoods)
                Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Button(
                        onClick = onStartCooking,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) { Text(stringResource(R.string.start_cooking), style = MaterialTheme.typography.titleMedium) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipeDetailContent(
    detail: RecipeDetail,
    checks: List<FoodCheck>?,
    modifier: Modifier = Modifier,
    stepFoods: List<List<String>>? = null,
) {
    val t = rememberTexts()
    val names = LocalFoodNames.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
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
                DishPicture(detail.englishTitle, detail.meal, detail.foods, size = 200.dp)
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
                facts(t, detail),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        detail.description?.let { description ->
            item { Text(description, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp)) }
        }
        if (checks != null) {
            // What you have, what's missing (with a swap when there is one), and what's assumed.
            val counted = checks.filter { it.status == FoodCheck.Status.Have || it.status == FoodCheck.Status.Missing }
            val have = counted.count { it.status == FoodCheck.Status.Have }
            item { SectionTitle(haveText(t, have, counted.size)) }
            itemsIndexed(checks, key = { i, c -> "check-$i-${c.food}" }) { _, check -> FoodCheckRow(check) }
        } else if (detail.foods.isNotEmpty()) {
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
        if (!names.isEnglish && !detail.translated) {
            // This recipe isn't translated yet; say so rather than surprise.
            item {
                Text(
                    stringResource(R.string.recipe_in_english),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
        item { SectionTitle(stringResource(R.string.ingredients)) }
        itemsIndexed(detail.ingredients) { _, line -> IngredientRow(line) }
        item { SectionTitle(stringResource(R.string.steps)) }
        itemsIndexed(detail.steps) { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    "${index + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(step, style = MaterialTheme.typography.bodyLarge)
                    stepFoods?.getOrNull(index)?.takeIf { it.isNotEmpty() }?.let { StepFoodRow(it) }
                }
            }
        }
    }
}

private fun facts(t: Texts, detail: RecipeDetail): String {
    val meal = t.get(
        when (detail.meal) {
            MealType.BREAKFAST -> R.string.kind_breakfast
            MealType.MAIN -> R.string.kind_main
            MealType.SIDE -> R.string.kind_side
            MealType.SWEET -> R.string.kind_sweet
            MealType.DRINK -> R.string.kind_drink
            MealType.BASICS -> R.string.kind_basics
        },
    )
    return listOfNotNull(
        detail.minutes?.let { t.get(R.string.duration_min, it) },
        meal,
        t.plural(R.plurals.steps_count, detail.steps.size),
    ).joinToString(" · ")
}

/** Small pictures of the foods a step uses. Screen readers hear "Uses onion, garlic". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepFoodRow(foods: List<String>) {
    val names = LocalFoodNames.current
    val uses = stringResource(R.string.uses, names.showAll(foods).joinToString(stringResource(R.string.list_separator)))
    FlowRow(
        modifier = Modifier.clearAndSetSemantics { contentDescription = uses },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        foods.forEach { food ->
            Box(
                Modifier.background(GrabPrepTheme.extra.panel, CircleShape).padding(3.dp),
                contentAlignment = Alignment.Center,
            ) { FoodPicture(food, size = 30.dp) }
        }
    }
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
        Text(LocalFoodNames.current.show(food), style = MaterialTheme.typography.bodyMedium)
    }
}

internal fun haveText(t: Texts, have: Int, total: Int): String =
    if (total == 0) t.get(R.string.have_none) else t.get(R.string.have_count, have, total)

@Composable
private fun FoodCheckRow(check: FoodCheck) {
    val extra = GrabPrepTheme.extra
    val names = LocalFoodNames.current
    val food = names.show(check.food)
    val swap = check.swap?.let(names::show)
    val description = when (check.status) {
        FoodCheck.Status.Have -> stringResource(R.string.check_have, food)
        FoodCheck.Status.Missing -> when {
            swap == null -> stringResource(R.string.check_missing, food)
            check.swapInKitchen -> stringResource(R.string.check_missing_swap_have, food, swap)
            else -> stringResource(R.string.check_missing_swap, food, swap)
        }
        FoodCheck.Status.Staple -> stringResource(R.string.check_staple, food)
        FoodCheck.Status.Optional -> stringResource(R.string.check_optional, food)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val dot = Modifier.size(12.dp)
        when (check.status) {
            FoodCheck.Status.Have -> Box(dot.background(extra.have, CircleShape))
            FoodCheck.Status.Missing -> Box(dot.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape))
            else -> Box(dot.border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape))
        }
        FoodPicture(check.food, size = 32.dp)
        Text(
            food,
            style = MaterialTheme.typography.bodyLarge,
            color = when (check.status) {
                FoodCheck.Status.Have, FoodCheck.Status.Missing -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.weight(1f),
        )
        val trailing = when (check.status) {
            FoodCheck.Status.Missing -> swap?.let { stringResource(R.string.swap_label, it) }
            FoodCheck.Status.Staple -> stringResource(R.string.staple_label)
            FoodCheck.Status.Optional -> stringResource(R.string.optional_label)
            FoodCheck.Status.Have -> null
        }
        if (trailing != null) {
            Text(
                trailing,
                style = MaterialTheme.typography.labelLarge,
                color = if (check.status == FoodCheck.Status.Missing && check.swapInKitchen) {
                    extra.have
                } else if (check.status == FoodCheck.Status.Missing) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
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
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Spacer(
                Modifier
                    .padding(top = 9.dp)
                    .size(5.dp)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
            )
            Text(line.text, style = MaterialTheme.typography.bodyLarge)
        }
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
                steps = listOf("Beat the eggs.", "Cook in butter for 3 minutes, add the cheese and fold."),
            ),
            stepFoods = listOf(listOf("eggs"), listOf("butter", "cheese")),
            checks = listOf(
                FoodCheck("eggs", FoodCheck.Status.Have),
                FoodCheck("cheese", FoodCheck.Status.Have),
                FoodCheck("butter", FoodCheck.Status.Missing, swap = "oil", swapInKitchen = true),
                FoodCheck("salt", FoodCheck.Status.Staple),
            ),
        )
    }
}
