package com.grabprep.app.ui.art

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.grabprep.app.ui.theme.GrabPrepTheme
import com.grabprep.app.ui.theme.Palette
import com.grabprep.app.ui.theme.plateColor
import com.grabprep.matching.DishPlanner
import com.grabprep.matching.FoodGroups
import com.grabprep.matching.MealType

/**
 * A recipe's picture, put together from the recipe itself: its kind of dish picks the bowl, plate,
 * glass or jar, its main food colours what's inside, its main foods sit on top, and the dishware
 * takes one of a few colours (see DishPlanner and tools/illustrations). Decorative, so screen readers skip it.
 */
@Composable
fun DishPicture(title: String, meal: MealType, foods: List<String>, modifier: Modifier = Modifier, size: Dp = 64.dp) {
    when (val photo = photoFor(PhotoPack.dishKey(title))) {
        PhotoPack.Result.Loading -> {
            Box(modifier.size(size).clearAndSetSemantics {})  // a blink, then the photo: no drawn picture flashing in between
            return
        }
        is PhotoPack.Result.Photo -> {
            Image(
                photo.image,
                contentDescription = null,
                modifier = modifier.size(size).clip(RoundedCornerShape(size / 6)).clearAndSetSemantics {},
                contentScale = ContentScale.Crop,
            )
            return
        }
        PhotoPack.Result.None -> Unit
    }
    val plan = remember(title, meal, foods) { DishPlanner.plan(title, meal, foods) }
    val layers = ArtResources.dish(plan.kind)
    val fill = plan.colour?.let { Color(0xFF000000.toInt() or it) }
    val ware = Color(0xFF000000.toInt() or plan.ware)
    val unit = size / 48f
    fun tintOf(layer: Layer): Color? = when (layer.tint) {
        Tint.NONE -> null
        Tint.FILL -> fill
        Tint.WARE -> ware
    }
    Box(modifier.size(size).clearAndSetSemantics {}) {
        layers.under.forEach { Drawn(it.res, tintOf(it)) }
        if (plan.creamy) Drawn(ArtResources.creamSwirl)
        val hero = plan.hero
        val heroSlot = layers.hero
        if (hero != null && heroSlot != null) OnDish(hero, heroSlot, unit)
        plan.toppings.zip(layers.slots).forEach { (food, slot) -> OnDish(food, slot, unit) }
        layers.over.forEach { Drawn(it.res, tintOf(it)) }
    }
}

@Composable
private fun BoxScope.Drawn(@DrawableRes res: Int, tint: Color? = null) {
    Image(
        painterResource(res),
        contentDescription = null,
        modifier = Modifier.matchParentSize(),
        colorFilter = tint?.let { ColorFilter.tint(it, BlendMode.Modulate) },
    )
}

/** A food shrunk onto the dish: its picture's base point (24, 42) lands on the slot. */
@Composable
private fun OnDish(food: String, slot: Slot, unit: Dp) {
    val res = ArtResources.foods[food] ?: return
    Image(
        painterResource(res),
        contentDescription = null,
        modifier = Modifier
            .offset(x = unit * (slot.x - 24f * slot.scale), y = unit * (slot.y - 42f * slot.scale))
            .size(unit * (48f * slot.scale)),
    )
}

/** A food's own picture, or a coloured dot with its first letter for a food that has none. */
@Composable
fun FoodPicture(food: String, modifier: Modifier = Modifier, size: Dp = 40.dp, alpha: Float = 1f) {
    when (val photo = photoFor(PhotoPack.foodKey(food))) {
        PhotoPack.Result.Loading -> {
            Box(modifier.size(size).clearAndSetSemantics {})
            return
        }
        is PhotoPack.Result.Photo -> {
            Image(photo.image, contentDescription = null, modifier = modifier.size(size).clearAndSetSemantics {}, alpha = alpha)
            return
        }
        PhotoPack.Result.None -> Unit
    }
    val res = ArtResources.foods[food.trim().lowercase()]
    if (res != null) {
        Image(painterResource(res), contentDescription = null, modifier = modifier.size(size), alpha = alpha)
    } else {
        Box(
            modifier.size(size).clearAndSetSemantics {}.padding(size / 8).background(FoodGroups.of(food).plateColor().copy(alpha = alpha), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                food.trim().take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = Palette.Aubergine.copy(alpha = alpha),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
internal fun DishPicturePreview() {
    GrabPrepTheme {
        DishPicture(
            "Cream of Tomato Soup",
            MealType.MAIN,
            listOf("tomatoes", "onion", "butter", "garlic", "cream", "mint"),
            size = 160.dp,
        )
    }
}

/** The photo for [key]: from memory at once if it was shown before, otherwise read on a background thread. */
@Composable
private fun photoFor(key: String): PhotoPack.Result {
    if (LocalInspectionMode.current) return PhotoPack.Result.None  // previews and screenshot tests show the drawn pictures
    val context = LocalContext.current
    val state = produceState(PhotoPack.peek(key), key) {
        if (value == PhotoPack.Result.Loading) value = withContext(Dispatchers.IO) { PhotoPack.load(context, key) }
    }
    return state.value
}
