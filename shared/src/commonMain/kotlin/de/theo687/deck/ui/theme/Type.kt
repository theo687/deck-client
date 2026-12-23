@file:OptIn(ExperimentalTextApi::class)

package de.theo687.deck.ui.theme

import androidx.compose.runtime.Composable
import de.theo687.deck.resources.fraunces_variable
import de.theo687.deck.resources.dm_sans_variable
import de.theo687.deck.resources.Res
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Fraunces (Serifen-Titel) und DM Sans (Fließtext), beide als Variable Font mitgeliefert (OFL). */
@Composable
private fun variable(resource: FontResource, weight: FontWeight) = Font(
    resource = resource,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val Fraunces: FontFamily
    @Composable get() = FontFamily(
    variable(Res.font.fraunces_variable, FontWeight.Normal),
    variable(Res.font.fraunces_variable, FontWeight.Medium),
    variable(Res.font.fraunces_variable, FontWeight.SemiBold),
)

val DmSans: FontFamily
    @Composable get() = FontFamily(
    variable(Res.font.dm_sans_variable, FontWeight.Normal),
    variable(Res.font.dm_sans_variable, FontWeight.Medium),
    variable(Res.font.dm_sans_variable, FontWeight.SemiBold),
)

@Composable
fun deckTypography(): Typography {
    val Fraunces = Fraunces
    val DmSans = DmSans
    return Typography(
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
}
