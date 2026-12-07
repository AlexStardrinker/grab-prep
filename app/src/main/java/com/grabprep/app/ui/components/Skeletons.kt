package com.grabprep.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Grey shapes of what is about to appear, shown while it loads instead of a spinner.

/** A column of placeholder recipe rows, shaped like the cards on Cook tonight and Saved. */
@Composable
fun SkeletonRecipeList(modifier: Modifier = Modifier, rows: Int = 6) {
    Pulsing(modifier.padding(horizontal = 16.dp), spacing = 22.dp) {
        repeat(rows) {
            Row(
                Modifier.padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Block(Modifier.size(68.dp), MaterialTheme.shapes.medium)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Line(0.8f, 18.dp)
                    Line(0.55f)
                    Line(0.65f)
                }
            }
        }
    }
}

/** The recipe page's shape: picture, title, then lines of text. */
@Composable
fun SkeletonRecipePage(modifier: Modifier = Modifier) {
    Pulsing(modifier.padding(horizontal = 20.dp), spacing = 14.dp) {
        Block(Modifier.fillMaxWidth().height(224.dp), MaterialTheme.shapes.large)
        Line(0.75f, 26.dp)
        Line(0.4f)
        repeat(5) { Line(if (it % 2 == 0) 0.9f else 0.7f, 18.dp) }
    }
}

@Composable
private fun Pulsing(modifier: Modifier, spacing: Dp, content: @Composable () -> Unit) {
    val alpha by rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 1f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "skeleton",
    )
    // progressSemantics: screen readers hear "in progress", as they did with the spinner.
    Column(
        modifier.fillMaxSize().progressSemantics().alpha(alpha),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) { content() }
}

@Composable
private fun Line(width: Float, height: Dp = 12.dp) {
    Block(Modifier.fillMaxWidth(width).height(height), MaterialTheme.shapes.small)
}

@Composable
private fun Block(modifier: Modifier, shape: Shape) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest, shape))
}
