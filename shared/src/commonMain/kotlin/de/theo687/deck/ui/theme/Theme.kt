package de.theo687.deck.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/** Alle Farb-Tokens einer Palette (wie die CSS-Variablen im UI-Entwurf). */
@Immutable
data class Tokens(
    val head: Color, val headInk: Color, val bg: Color, val surface: Color, val sunk: Color, val line: Color,
    val ink: Color, val ink2: Color, val accent: Color, val accentInk: Color, val accentSoft: Color,
    val ok: Color, val warn: Color, val err: Color,
)

/** Palette-Schlüssel wie in den Einstellungen gespeichert: "Graphite" (Standard) oder "Olive". */
const val PALETTE_GRAPHITE = "Graphite"
const val PALETTE_OLIVE = "Olive"

fun baseTokens(dark: Boolean, palette: String = PALETTE_GRAPHITE): Tokens = when {
    palette == PALETTE_OLIVE && dark -> OliveDark.run { Tokens(Head, HeadInk, Bg, Surface, Sunk, Line, Ink, Ink2, Accent, AccentInk, AccentSoft, Ok, Warn, Err) }
    palette == PALETTE_OLIVE -> OliveLight.run { Tokens(Head, HeadInk, Bg, Surface, Sunk, Line, Ink, Ink2, Accent, AccentInk, AccentSoft, Ok, Warn, Err) }
    dark -> GraphiteDark.run { Tokens(Head, HeadInk, Bg, Surface, Sunk, Line, Ink, Ink2, Accent, AccentInk, AccentSoft, Ok, Warn, Err) }
    else -> GraphiteLight.run { Tokens(Head, HeadInk, Bg, Surface, Sunk, Line, Ink, Ink2, Accent, AccentInk, AccentSoft, Ok, Warn, Err) }
}

/** Frei einstellbare Tokens (Schlüssel wie im Entwurf) und ihre Beschriftung. */
val editableTokens = listOf(
    "head" to "Kopfzeile", "bg" to "Hintergrund", "surface" to "Karten",
    "ink" to "Text", "ink2" to "Zweittext", "accent" to "Akzent",
)

fun parseHex(hex: String): Color? {
    val h = hex.trim().removePrefix("#")
    if (h.length != 6) return null
    return h.toLongOrNull(16)?.let { Color(0xFF000000 or it) }
}

fun Color.toHex(): String {
    fun c(v: Float) = (v * 255f + 0.5f).toInt().coerceIn(0, 255).toString(16).padStart(2, '0')
    return "#" + c(red) + c(green) + c(blue)
}

fun contrastRatio(a: Color, b: Color): Float {
    val l1 = maxOf(a.luminance(), b.luminance())
    val l2 = minOf(a.luminance(), b.luminance())
    return (l1 + 0.05f) / (l2 + 0.05f)
}

private fun readableOn(bg: Color, a: Color, b: Color) = if (contrastRatio(bg, a) >= contrastRatio(bg, b)) a else b

/** Wendet Nutzer-Farben an; abgeleitete Töne (Schrift auf Akzent, Linien, weicher Akzent) passen sich an. */
fun applyOverrides(base: Tokens, overrides: Map<String, String>, dark: Boolean): Tokens {
    fun o(k: String) = overrides[k]?.let(::parseHex)
    var t = base
    o("head")?.let { t = t.copy(head = it, headInk = readableOn(it, Color(0xFFEDEDEE), Color(0xFF161617))) }
    o("bg")?.let { t = t.copy(bg = it, sunk = lerp(it, if (dark) Color.Black else t.ink, if (dark) 0.3f else 0.06f), line = lerp(it, t.ink, 0.12f)) }
    o("surface")?.let { t = t.copy(surface = it) }
    o("ink")?.let { t = t.copy(ink = it) }
    o("ink2")?.let { t = t.copy(ink2 = it) }
    o("accent")?.let { t = t.copy(accent = it, accentInk = readableOn(it, Color(0xFF111111), Color.White), accentSoft = lerp(t.bg, it, 0.2f)) }
    return t
}

/** Tokens, die Material 3 nicht kennt (Kopfzeile, Zweittext, Status, weicher Akzent). */
@Immutable
data class DeckColors(
    val head: Color, val headInk: Color, val sunk: Color, val line: Color, val ink2: Color,
    val accentInk: Color, val accentSoft: Color, val ok: Color, val warn: Color, val err: Color,
)

private fun Tokens.toDeckColors() = DeckColors(head, headInk, sunk, line, ink2, accentInk, accentSoft, ok, warn, err)

private fun Tokens.toScheme(dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = accent, onPrimary = accentInk, primaryContainer = accentSoft, onPrimaryContainer = accent,
        secondary = ink2, onSecondary = bg, background = bg, onBackground = ink,
        surface = surface, onSurface = ink, surfaceVariant = sunk, onSurfaceVariant = ink2,
        surfaceContainer = surface, surfaceContainerHigh = surface, surfaceContainerHighest = sunk,
        inverseSurface = ink, inverseOnSurface = bg, inversePrimary = bg,
        outline = line, outlineVariant = line, error = err, onError = bg,
    )
} else {
    lightColorScheme(
        primary = accent, onPrimary = accentInk, primaryContainer = accentSoft, onPrimaryContainer = accent,
        secondary = ink2, onSecondary = surface, background = bg, onBackground = ink,
        surface = surface, onSurface = ink, surfaceVariant = sunk, onSurfaceVariant = ink2,
        surfaceContainer = surface, surfaceContainerHigh = surface, surfaceContainerHighest = sunk,
        inverseSurface = ink, inverseOnSurface = bg, inversePrimary = bg,
        outline = line, outlineVariant = line, error = err, onError = surface,
    )
}

/** Eckenradien aus dem Entwurf: Karten 18, Boards 20, Buttons 17, Felder 15, Blätter 26. */
private val DeckShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

private val LocalDeckColors = staticCompositionLocalOf { baseTokens(true).toDeckColors() }

object DeckTheme {
    val colors: DeckColors
        @Composable @ReadOnlyComposable get() = LocalDeckColors.current
}

/** Dunkelmodus zuerst: Standard ist [ThemeMode.Dark]. Kein Dynamic Color, die Palette ist bewusst fest. */
enum class ThemeMode { Dark, Light, System }

@Composable
fun DeckTheme(
    mode: ThemeMode = ThemeMode.Dark,
    palette: String = PALETTE_GRAPHITE,
    overridesDark: Map<String, String> = emptyMap(),
    overridesLight: Map<String, String> = emptyMap(),
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> isSystemInDarkTheme()
    }
    val tokens = applyOverrides(baseTokens(dark, palette), if (dark) overridesDark else overridesLight, dark)
    CompositionLocalProvider(LocalDeckColors provides tokens.toDeckColors()) {
        MaterialTheme(colorScheme = tokens.toScheme(dark), typography = deckTypography(), shapes = DeckShapes, content = content)
    }
}
