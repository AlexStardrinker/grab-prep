package com.grabprep.app.ui.cook

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.activity.compose.LocalActivity
import androidx.core.view.WindowCompat
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grabprep.app.GrabPrepApp
import com.grabprep.app.data.recipes.RecipeCatalog
import com.grabprep.app.data.recipes.RecipeDetail
import com.grabprep.app.R
import com.grabprep.app.i18n.LocalFoodNames
import com.grabprep.app.i18n.LocalRecipeTexts
import androidx.compose.ui.res.stringResource
import com.grabprep.app.ui.art.ArtResources
import com.grabprep.app.ui.art.FoodPicture
import com.grabprep.app.ui.theme.Palette
import com.grabprep.matching.StepTimers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One timer in cook mode. Running when [endsAt] is set; paused or not started otherwise. */
private data class CookTimer(val totalSeconds: Int, val leftSeconds: Int = totalSeconds, val endsAt: Long? = null) {
    fun left(now: Long): Int = endsAt?.let { ((it - now + 999) / 1000).toInt().coerceAtLeast(0) } ?: leftSeconds
}

private val Ink = Palette.Eggshell
private val InkSoft = Palette.Eggshell.copy(alpha = 0.7f)

/**
 * Cook mode: one step per screen in big type on a dark background, with timers found in the step
 * text. The screen stays on. Swipe or tap "Next step".
 */
@Composable
fun CookModeScreen(recipeId: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as GrabPrepApp
    val recipeTexts = LocalRecipeTexts.current
    val detail by produceState<RecipeDetail?>(null, recipeId, recipeTexts) {
        value = withContext(Dispatchers.IO) { app.bundledRecipes.detail(recipeId)?.let(recipeTexts::detail) }
            ?: RecipeDetail(id = recipeId, title = "", foods = emptyList(), ingredients = emptyList(), steps = emptyList())
    }
    val catalog by produceState<RecipeCatalog?>(null) { value = app.recipeCatalog.await() }
    val stepFoods = remember(detail, catalog) {
        val d = detail ?: return@remember null
        catalog?.stepFoodsOf(d) { it in ArtResources.foods }
    }
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    // Cook mode is dark in both themes, so the status and navigation bar icons must be light here.
    val window = LocalActivity.current?.window
    DisposableEffect(window, view) {
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        val darkStatusIcons = bars?.isAppearanceLightStatusBars ?: false
        val darkNavIcons = bars?.isAppearanceLightNavigationBars ?: false
        bars?.isAppearanceLightStatusBars = false
        bars?.isAppearanceLightNavigationBars = false
        onDispose {
            bars?.isAppearanceLightStatusBars = darkStatusIcons
            bars?.isAppearanceLightNavigationBars = darkNavIcons
        }
    }
    Box(
        modifier
            .fillMaxSize()
            .background(Palette.AubergineNight)
            .safeDrawingPadding(),
    ) {
        val s = detail?.steps
        when {
            s == null -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = Palette.Saffron)
            s.isEmpty() -> Text(stringResource(R.string.cook_no_steps), color = Ink, modifier = Modifier.align(Alignment.Center))
            else -> CookSteps(s, detail?.englishSteps ?: s, stepFoods, onClose)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CookSteps(steps: List<String>, englishSteps: List<String>, stepFoods: List<List<String>>?, onClose: () -> Unit) {
    val pager = rememberPagerState { steps.size }
    val scope = rememberCoroutineScope()
    val timers = remember { mutableStateMapOf<String, CookTimer>() }
    val fired = remember { HashSet<String>() }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            timers.forEach { (key, timer) ->
                if (timer.endsAt != null && timer.left(now) == 0 && fired.add(key)) beep()
            }
            delay(250)
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.cook_step_of, pager.currentPage + 1, steps.size),
                style = MaterialTheme.typography.titleMedium,
                color = Ink,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onClose) { Text(stringResource(R.string.close), color = Ink, style = MaterialTheme.typography.titleMedium) }
        }
        LinearProgressIndicator(
            progress = { (pager.currentPage + 1f) / steps.size },
            color = Palette.Saffron,
            trackColor = Color.White.copy(alpha = 0.15f),
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )
        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    steps[page],
                    color = Ink,
                    fontSize = 26.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineSmall,
                )
                stepFoods?.getOrNull(page)?.takeIf { it.isNotEmpty() }?.let { CookStepFoods(it) }
                // Timers come from the English step, so they work whatever language is shown.
                StepTimers.find(englishSteps.getOrElse(page) { steps[page] }).forEachIndexed { index, seconds ->
                    val key = "$page-$index"
                    val timer = timers[key] ?: CookTimer(seconds)
                    TimerButton(timer, now) {
                        timers[key] = when {
                            timer.endsAt != null && timer.left(now) == 0 -> {
                                fired.remove(key)
                                CookTimer(seconds)
                            }
                            timer.endsAt != null -> timer.copy(leftSeconds = timer.left(now), endsAt = null)
                            else -> timer.copy(endsAt = System.currentTimeMillis() + timer.leftSeconds * 1000L)
                        }
                    }
                }
                Text(
                    stringResource(R.string.cook_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSoft,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
            if (pager.currentPage > 0) {
                OutlinedButton(
                    onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                    modifier = Modifier.heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.back), color = Ink) }
            }
            val last = pager.currentPage == steps.size - 1
            Button(
                onClick = { if (last) onClose() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Palette.Aubergine),
                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
            ) { Text(stringResource(if (last) R.string.cook_done else R.string.cook_next), style = MaterialTheme.typography.titleMedium) }
        }
    }
}

/** The foods this step uses, as pictures with their names, so you can grab them before you start. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CookStepFoods(foods: List<String>) {
    val names = LocalFoodNames.current
    val uses = stringResource(R.string.uses, names.showAll(foods).joinToString(stringResource(R.string.list_separator)))
    FlowRow(
        modifier = Modifier.clearAndSetSemantics { contentDescription = uses },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        foods.forEach { food ->
            Row(
                Modifier
                    .background(Palette.Eggshell, MaterialTheme.shapes.small)
                    .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FoodPicture(food, size = 36.dp)
                Text(names.show(food), style = MaterialTheme.typography.titleMedium, color = Palette.Aubergine)
            }
        }
    }
}

@Composable
private fun TimerButton(timer: CookTimer, now: Long, onClick: () -> Unit) {
    val left = timer.left(now)
    val running = timer.endsAt != null && left > 0
    val done = timer.endsAt != null && left == 0
    val action = stringResource(
        when {
            done -> R.string.timer_done
            running -> R.string.timer_pause
            timer.leftSeconds < timer.totalSeconds -> R.string.timer_resume
            else -> R.string.timer_start
        },
    )
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (done) Palette.Tomato else Palette.Saffron, MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClickLabel = action, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            StepTimers.format(left),
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (done) Color.White else Palette.Aubergine,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            action,
            style = MaterialTheme.typography.titleMedium,
            color = if (done) Color.White else Palette.Aubergine,
        )
    }
}

/** A short alarm beep when a timer ends. Uses the alarm volume; needs no permission. */
private fun beep() {
    runCatching {
        val tone = ToneGenerator(AudioManager.STREAM_ALARM, 90)
        tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 1500)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ tone.release() }, 2000)
    }
}
