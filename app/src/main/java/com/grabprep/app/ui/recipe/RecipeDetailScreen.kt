package com.grabprep.app.ui.recipe

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grabprep.app.GrabPrepApp
import com.grabprep.app.R
import com.grabprep.app.data.recipes.IngredientLine
import com.grabprep.app.data.recipes.RecipeCatalog
import com.grabprep.app.data.recipes.RecipeDetail
import com.grabprep.app.data.recipes.RecipeRows
import com.grabprep.app.data.recipes.RecipeSource
import com.grabprep.app.ui.components.BackBar
import com.grabprep.app.ui.components.Plate
import com.grabprep.app.ui.theme.GrabPrepTheme
import com.grabprep.matching.Swaps
import kotlinx.coroutines.Dispatchers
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
    val state by produceState<DetailState>(DetailState.Loading, recipeId) {
        value = withContext(Dispatchers.IO) {
            app.bundledRecipes.detail(recipeId)?.let { DetailState.Loaded(it) } ?: DetailState.NotFound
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

    Column(modifier) {
        BackBar(onBack = onBack) {
            IconButton(onClick = { app.savedRecipes.toggle(recipeId) }) {
                Icon(
                    painterResource(if (isSaved) R.drawable.ic_heart else R.drawable.ic_heart_outline),
                    contentDescription = if (isSaved) "Remove from saved" else "Save recipe",
                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        when (val s = state) {
            DetailState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            DetailState.NotFound -> Text("This recipe could not be found.", Modifier.padding(16.dp))
            is DetailState.Loaded -> {
                RecipeDetailContent(s.detail, checks, Modifier.weight(1f))
                Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Button(
                        onClick = onStartCooking,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) { Text("Start cooking", style = MaterialTheme.typography.titleMedium) }
                }
            }
        }
    }
}

@Composable
fun RecipeDetailContent(detail: RecipeDetail, checks: List<FoodCheck>?, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            Box(Modifier.fillMaxWidth().padding(bottom = 12.dp), contentAlignment = Alignment.Center) {
                Plate(detail.foods, size = 112.dp)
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
                "By ${detail.author} · ${detail.source.name}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item { FactChips(detail, Modifier.padding(top = 8.dp)) }
        if (checks != null) {
            val counted = checks.filter { it.status == FoodCheck.Status.Have || it.status == FoodCheck.Status.Missing }
            val have = counted.count { it.status == FoodCheck.Status.Have }
            item { SectionTitle(haveText(have, counted.size)) }
            itemsIndexed(checks, key = { i, c -> "check-$i-${c.food}" }) { _, check -> FoodCheckRow(check) }
        }
        item { SectionTitle("Ingredients") }
        itemsIndexed(detail.ingredients) { _, line -> IngredientRow(line) }
        item { SectionTitle("Steps") }
        itemsIndexed(detail.steps) { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    "${index + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(step, style = MaterialTheme.typography.bodyLarge)
            }
        }
        item {
            HorizontalDivider(Modifier.padding(top = 16.dp, bottom = 8.dp))
            Text(attribution(detail), style = MaterialTheme.typography.bodySmall)
        }
    }
}

internal fun haveText(have: Int, total: Int): String = if (total == 0) "What you need" else "You have $have of $total"

@Composable
private fun FoodCheckRow(check: FoodCheck) {
    val extra = GrabPrepTheme.extra
    val description = when (check.status) {
        FoodCheck.Status.Have -> "${check.food}, you have it"
        FoodCheck.Status.Missing -> "${check.food}, missing" +
            (check.swap?.let { if (check.swapInKitchen) ". You could use $it, which you have" else ". You could use $it" } ?: "")
        FoodCheck.Status.Staple -> "${check.food}, assumed in your kitchen"
        FoodCheck.Status.Optional -> "${check.food}, optional"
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
        Text(
            check.food,
            style = MaterialTheme.typography.bodyLarge,
            color = when (check.status) {
                FoodCheck.Status.Have, FoodCheck.Status.Missing -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.weight(1f),
        )
        val trailing = when (check.status) {
            FoodCheck.Status.Missing -> check.swap?.let { "Swap: $it" }
            FoodCheck.Status.Staple -> "in every kitchen"
            FoodCheck.Status.Optional -> "optional"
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

/** "25 min", "6 steps": small outlined chips under the title. */
@Composable
private fun FactChips(detail: RecipeDetail, modifier: Modifier = Modifier) {
    val facts = listOfNotNull(
        detail.minutes?.let { RecipeRows.durationText(it) },
        detail.steps.size.let { if (it == 1) "1 step" else "$it steps" },
    )
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        facts.forEach { fact ->
            Text(
                fact,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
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

/** The credit line CC BY and CC BY-SA require: who made it, where it's from, the licence, and that it was changed. */
@Composable
private fun attribution(detail: RecipeDetail) = buildAnnotatedString {
    val linkStyle = TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline))
    append("\"${detail.title}\" by ${detail.author}, from ")
    withLink(LinkAnnotation.Url(detail.url, linkStyle)) { append(detail.source.name) }
    append(", licensed under ")
    withLink(LinkAnnotation.Url(detail.source.licenceUrl, linkStyle)) { append(detail.source.licence) }
    append(". Adapted for Grab&Prep: reformatted, and ingredient names simplified for matching.")
}

@Preview(showBackground = true)
@Composable
private fun RecipeDetailPreview() {
    GrabPrepTheme {
        RecipeDetailContent(
            RecipeDetail(
                id = "1",
                title = "Cheese omelette",
                author = "Wikibooks contributors",
                url = "https://en.wikibooks.org/wiki/Cookbook:Omelette",
                source = RecipeSource("wikibooks", "Wikibooks Cookbook", "CC BY-SA 4.0", "https://creativecommons.org/licenses/by-sa/4.0/"),
                foods = listOf("eggs", "cheese", "butter"),
                minutes = 15,
                ingredients = listOf(IngredientLine("For the eggs", true), IngredientLine("2 eggs", false), IngredientLine("30 g cheese, grated", false)),
                steps = listOf("Beat the eggs.", "Cook in butter for 3 minutes, add the cheese and fold."),
            ),
            checks = listOf(
                FoodCheck("eggs", FoodCheck.Status.Have),
                FoodCheck("cheese", FoodCheck.Status.Have),
                FoodCheck("butter", FoodCheck.Status.Missing, swap = "oil", swapInKitchen = true),
                FoodCheck("salt", FoodCheck.Status.Staple),
            ),
        )
    }
}
