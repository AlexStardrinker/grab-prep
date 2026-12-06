package com.grabprep.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.grabprep.app.R

/** Figtree (SIL Open Font License), one variable font file covering weights 300 to 900. */
@OptIn(ExperimentalTextApi::class)
private fun figtree(weight: FontWeight) = Font(
    R.font.figtree,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val Figtree = FontFamily(
    figtree(FontWeight.Normal),
    figtree(FontWeight.Medium),
    figtree(FontWeight.SemiBold),
    figtree(FontWeight.Bold),
    figtree(FontWeight.ExtraBold),
)

private val base = Typography()

private fun TextStyle.figtree(weight: FontWeight? = null) =
    copy(fontFamily = Figtree, fontWeight = weight ?: fontWeight)

/** Material's type scale in Figtree, with bold titles and a little tighter headline spacing. */
internal val GrabPrepTypography = Typography(
    displayLarge = base.displayLarge.figtree(FontWeight.ExtraBold),
    displayMedium = base.displayMedium.figtree(FontWeight.ExtraBold),
    displaySmall = base.displaySmall.figtree(FontWeight.ExtraBold),
    headlineLarge = base.headlineLarge.figtree(FontWeight.ExtraBold).copy(letterSpacing = (-0.5).sp),
    headlineMedium = base.headlineMedium.figtree(FontWeight.ExtraBold).copy(letterSpacing = (-0.4).sp),
    headlineSmall = base.headlineSmall.figtree(FontWeight.ExtraBold).copy(letterSpacing = (-0.3).sp),
    titleLarge = base.titleLarge.figtree(FontWeight.Bold),
    titleMedium = base.titleMedium.figtree(FontWeight.Bold),
    titleSmall = base.titleSmall.figtree(FontWeight.Bold),
    bodyLarge = base.bodyLarge.figtree(),
    bodyMedium = base.bodyMedium.figtree(),
    bodySmall = base.bodySmall.figtree(),
    labelLarge = base.labelLarge.figtree(FontWeight.SemiBold),
    labelMedium = base.labelMedium.figtree(FontWeight.SemiBold),
    labelSmall = base.labelSmall.figtree(FontWeight.SemiBold),
)
