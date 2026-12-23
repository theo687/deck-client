@file:OptIn(ExperimentalTextApi::class)

package de.theo687.deck.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import de.theo687.deck.R

/** Fraunces (Serifen-Titel) und DM Sans (Fließtext), beide als Variable Font mitgeliefert (OFL). */
private fun variable(resId: Int, weight: FontWeight) = Font(
    resId = resId,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val Fraunces = FontFamily(
    variable(R.font.fraunces_variable, FontWeight.Normal),
    variable(R.font.fraunces_variable, FontWeight.Medium),
    variable(R.font.fraunces_variable, FontWeight.SemiBold),
)

val DmSans = FontFamily(
    variable(R.font.dm_sans_variable, FontWeight.Normal),
    variable(R.font.dm_sans_variable, FontWeight.Medium),
    variable(R.font.dm_sans_variable, FontWeight.SemiBold),
)

val DeckTypography = Typography(
    displayLarge = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Medium, fontSize = 44.sp, lineHeight = 47.sp, letterSpacing = (-0.02).em),
    displayMedium = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Medium, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-0.02).em),
    headlineLarge = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Medium, fontSize = 40.sp, lineHeight = 43.sp, letterSpacing = (-0.02).em),
    headlineMedium = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Medium, fontSize = 30.sp, lineHeight = 32.sp, letterSpacing = (-0.02).em),
    headlineSmall = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Medium, fontSize = 31.sp, lineHeight = 33.sp, letterSpacing = (-0.02).em),
    titleLarge = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Medium, fontSize = 27.sp, lineHeight = 29.sp, letterSpacing = (-0.02).em),
    titleMedium = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
)
