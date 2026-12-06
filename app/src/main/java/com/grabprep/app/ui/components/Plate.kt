package com.grabprep.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.grabprep.app.ui.theme.GrabPrepTheme
import com.grabprep.app.ui.theme.plateColor
import com.grabprep.matching.FoodGroup
import com.grabprep.matching.FoodGroups

/**
 * A recipe's "plate": a ring coloured by its main food groups. Recipes have no photos (they are
 * copyrighted), so this gives each dish a quick visual identity: salads green, pasta golden,
 * curries orange. Decorative only, so screen readers skip it.
 */
@Composable
fun Plate(foods: List<String>, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val groups = remember(foods) { FoodGroups.plate(foods, max = 4) }
    PlateRing(groups, modifier.size(size))
}

@Composable
fun PlateRing(groups: List<FoodGroup>, modifier: Modifier = Modifier) {
    val centre = GrabPrepTheme.extra.plateCentre
    val rim = GrabPrepTheme.extra.panel
    val colors = groups.map { it.plateColor() }
    Canvas(modifier) {
        val ring = size.minDimension * 0.2f
        val inset = ring / 2
        val arcSize = Size(size.minDimension - ring, size.minDimension - ring)
        val topLeft = Offset((size.width - arcSize.width) / 2, (size.height - arcSize.height) / 2)
        // Small gaps between segments read as separate foods; none when the plate has one colour.
        val gap = if (colors.size > 1) 6f else 0f
        val sweep = 360f / colors.size
        colors.forEachIndexed { i, color ->
            drawArc(
                color = color,
                startAngle = -90f + i * sweep + gap / 2,
                sweepAngle = sweep - gap,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = ring),
            )
        }
        val inner = size.minDimension / 2 - ring - inset / 2
        drawCircle(color = rim, radius = inner)
        drawCircle(color = centre, radius = inner * 0.72f)
    }
}

@Preview(showBackground = true)
@Composable
private fun PlatePreview() {
    GrabPrepTheme {
        Plate(listOf("eggs", "spinach", "feta", "artichoke", "bell pepper"), size = 96.dp)
    }
}
