package com.grabprep.app.ui.tutorial

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.grabprep.app.R
import com.grabprep.app.ui.art.DishPicture
import com.grabprep.app.ui.art.FoodPicture
import com.grabprep.app.ui.theme.LocalExtraColors
import com.grabprep.matching.MealType
import kotlinx.coroutines.launch

private enum class Page(@param:StringRes val title: Int, @param:StringRes val body: Int) {
    Kitchen(R.string.tutorial_kitchen_title, R.string.tutorial_kitchen_body),
    Cook(R.string.tutorial_cook_title, R.string.tutorial_cook_body),
    Daily(R.string.tutorial_daily_title, R.string.tutorial_daily_body),
    Unlock(R.string.tutorial_unlock_title, R.string.tutorial_unlock_body),
}

/** Four short pages on how the app works, shown once. Swipe or tap Next; Skip leaves at any point. */
@Composable
fun TutorialScreen(onDone: () -> Unit) {
    val pager = rememberPagerState { Page.entries.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == Page.entries.lastIndex

    BackHandler(enabled = pager.currentPage > 0) {
        scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp), Alignment.CenterEnd) {
                if (!last) TextButton(onClick = onDone) { Text(stringResource(R.string.tutorial_skip)) }
            }
            HorizontalPager(pager, Modifier.weight(1f)) { index -> PageContent(Page.entries[index]) }
            // Dots are only decoration: TalkBack reads each page's own text.
            Row(Modifier.padding(16.dp).clearAndSetSemantics {}, Arrangement.spacedBy(8.dp)) {
                repeat(Page.entries.size) { index ->
                    val colour = if (index == pager.currentPage) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                    Box(Modifier.size(8.dp).background(colour, CircleShape))
                }
            }
            Button(
                onClick = {
                    if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                },
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp).heightIn(min = 52.dp),
            ) {
                Text(stringResource(if (last) R.string.tutorial_start else R.string.tutorial_next))
            }
        }
    }
}

@Composable
private fun PageContent(page: Page) {
    // Centred when it fits, scrollable with large text or a short screen.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).fillMaxWidth().heightIn(min = maxHeight).padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(220.dp).background(LocalExtraColors.current.panel, CircleShape),
                Alignment.Center,
            ) { Picture(page) }
            Text(
                stringResource(page.title),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 32.dp).semantics { heading() },
            )
            Text(
                stringResource(page.body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp, bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun Picture(page: Page) {
    when (page) {
        Page.Kitchen -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row {
                FoodPicture("eggs", size = 72.dp)
                FoodPicture("tomatoes", size = 72.dp)
            }
            Row {
                FoodPicture("cheese", size = 72.dp)
                FoodPicture("milk", size = 72.dp)
            }
        }
        Page.Cook -> DishPicture("Tomato Pasta", MealType.MAIN, listOf("pasta", "tomatoes", "basil"), size = 160.dp)
        Page.Daily -> DishPicture("Pancakes", MealType.BREAKFAST, listOf("eggs", "milk", "strawberries"), size = 160.dp)
        Page.Unlock -> DishPicture("Chocolate Cake", MealType.SWEET, listOf("chocolate", "strawberries"), size = 160.dp)
    }
}
