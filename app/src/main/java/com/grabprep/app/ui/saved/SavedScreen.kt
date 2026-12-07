package com.grabprep.app.ui.saved

import androidx.compose.ui.res.stringResource
import com.grabprep.app.i18n.LocalRecipeTexts
import com.grabprep.app.i18n.rememberTexts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grabprep.app.GrabPrepApp
import com.grabprep.app.R
import com.grabprep.app.data.recipes.RecipeCatalog
import com.grabprep.app.ui.art.DishPicture
import com.grabprep.app.ui.components.EmptyState
import com.grabprep.app.ui.components.ScreenTitle
import com.grabprep.app.ui.components.SkeletonRecipeList
import com.grabprep.app.ui.recipes.factsText
import com.grabprep.app.ui.theme.GrabPrepTheme
import com.grabprep.matching.Recipe

/** Recipes the user hearted, newest first, kept on the phone. */
@Composable
fun SavedScreen(onOpenRecipe: (String) -> Unit, onGoToCook: () -> Unit, modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as GrabPrepApp
    val ids by app.savedRecipes.ids.collectAsStateWithLifecycle()
    val catalog by produceState<RecipeCatalog?>(null) { value = app.recipeCatalog.await() }
    val recipes = catalog?.let { c -> ids.mapNotNull { c.byId[it] } }.orEmpty()
    Column(modifier) {
        ScreenTitle(stringResource(R.string.tab_saved))
        if (catalog == null && ids.isNotEmpty()) {
            SkeletonRecipeList(Modifier.padding(top = 4.dp), rows = minOf(ids.size, 6))
        } else if (recipes.isEmpty()) {
            EmptyState(
                icon = R.drawable.ic_heart_outline,
                title = stringResource(R.string.saved_empty_title),
                body = stringResource(R.string.saved_empty_body),
                actionLabel = stringResource(R.string.saved_empty_action),
                onAction = onGoToCook,
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(recipes, key = { it.id }) { recipe ->
                    SavedCard(recipe, onOpen = { onOpenRecipe(recipe.id) }, onUnsave = { app.savedRecipes.toggle(recipe.id) })
                }
            }
        }
    }
}

@Composable
private fun SavedCard(recipe: Recipe, onOpen: () -> Unit, onUnsave: () -> Unit) {
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val foods = remember(recipe.id) { recipe.ingredients.map { it.name } }
            Box(
                Modifier.size(60.dp).background(GrabPrepTheme.extra.panel, MaterialTheme.shapes.medium),
                contentAlignment = Alignment.Center,
            ) {
                DishPicture(recipe.title, recipe.meal, foods, size = 56.dp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(LocalRecipeTexts.current.title(recipe), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val facts = factsText(rememberTexts(), recipe)
                if (facts.isNotEmpty()) {
                    Text(facts, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onUnsave) {
                Icon(
                    painterResource(R.drawable.ic_heart),
                    contentDescription = stringResource(R.string.saved_remove, recipe.title),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
