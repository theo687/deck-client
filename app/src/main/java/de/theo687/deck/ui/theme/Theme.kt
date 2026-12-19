package de.theo687.deck.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Tokens, die Material 3 nicht kennt (Kopfzeile, Zweittext, Status, weicher Akzent). */
@Immutable
data class DeckColors(
    val head: Color,
    val headInk: Color,
    val sunk: Color,
    val line: Color,
    val ink2: Color,
    val accentSoft: Color,
    val ok: Color,
    val warn: Color,
    val err: Color,
)

private val DarkDeckColors = DeckColors(
    head = GraphiteDark.Head, headInk = GraphiteDark.HeadInk, sunk = GraphiteDark.Sunk,
    line = GraphiteDark.Line, ink2 = GraphiteDark.Ink2, accentSoft = GraphiteDark.AccentSoft,
    ok = GraphiteDark.Ok, warn = GraphiteDark.Warn, err = GraphiteDark.Err,
)

private val LightDeckColors = DeckColors(
    head = GraphiteLight.Head, headInk = GraphiteLight.HeadInk, sunk = GraphiteLight.Sunk,
    line = GraphiteLight.Line, ink2 = GraphiteLight.Ink2, accentSoft = GraphiteLight.AccentSoft,
    ok = GraphiteLight.Ok, warn = GraphiteLight.Warn, err = GraphiteLight.Err,
)

private val DarkScheme = darkColorScheme(
    primary = GraphiteDark.Accent,
    onPrimary = GraphiteDark.AccentInk,
    primaryContainer = GraphiteDark.AccentSoft,
    onPrimaryContainer = GraphiteDark.Accent,
    secondary = GraphiteDark.Ink2,
    onSecondary = GraphiteDark.Bg,
    background = GraphiteDark.Bg,
    onBackground = GraphiteDark.Ink,
    surface = GraphiteDark.Surface,
    onSurface = GraphiteDark.Ink,
    surfaceVariant = GraphiteDark.Sunk,
    onSurfaceVariant = GraphiteDark.Ink2,
    outline = GraphiteDark.Line,
    outlineVariant = GraphiteDark.Line,
    error = GraphiteDark.Err,
    onError = GraphiteDark.Bg,
)

private val LightScheme = lightColorScheme(
    primary = GraphiteLight.Accent,
    onPrimary = GraphiteLight.AccentInk,
    primaryContainer = GraphiteLight.AccentSoft,
    onPrimaryContainer = GraphiteLight.Accent,
    secondary = GraphiteLight.Ink2,
    onSecondary = GraphiteLight.Surface,
    background = GraphiteLight.Bg,
    onBackground = GraphiteLight.Ink,
    surface = GraphiteLight.Surface,
    onSurface = GraphiteLight.Ink,
    surfaceVariant = GraphiteLight.Sunk,
    onSurfaceVariant = GraphiteLight.Ink2,
    outline = GraphiteLight.Line,
    outlineVariant = GraphiteLight.Line,
    error = GraphiteLight.Err,
    onError = GraphiteLight.Surface,
)

private val DeckShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

private val LocalDeckColors = staticCompositionLocalOf { DarkDeckColors }

object DeckTheme {
    val colors: DeckColors
        @Composable @ReadOnlyComposable get() = LocalDeckColors.current
}

/**
 * Dunkelmodus zuerst: Standard ist [ThemeMode.Dark]. Das System-Theme kann in den Einstellungen
 * (spätere Meilensteine) gewählt werden. Kein Dynamic Color, die Palette ist bewusst fest.
 */
enum class ThemeMode { Dark, Light, System }

@Composable
fun DeckTheme(
    mode: ThemeMode = ThemeMode.Dark,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> isSystemInDarkTheme()
    }
    CompositionLocalProvider(LocalDeckColors provides if (dark) DarkDeckColors else LightDeckColors) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = DeckTypography,
            shapes = DeckShapes,
            content = content,
        )
    }
}
