package de.theo687.deck.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Farb-Tokens der Palette „Graphit + Papier“, 1:1 aus dem UI-Entwurf (data-pal="g").
 * Farbe gehört allein den Boards, die Oberfläche bleibt neutral. Dunkel ist der Standard.
 */
object GraphiteDark {
    val Head = Color(0xFF0A0A0B)
    val HeadInk = Color(0xFFEDEDEE)
    val Bg = Color(0xFF1B1B1D)
    val Surface = Color(0xFF29292C)
    val Sunk = Color(0xFF111112)
    val Line = Color(0xFF3D3D42)
    val Ink = Color(0xFFF0EFEC)
    val Ink2 = Color(0xFFADADB2)
    val Accent = Color(0xFFF0EEE7)
    val AccentInk = Color(0xFF161617)
    val AccentSoft = Color(0xFF3C3C41)
    val Ok = Color(0xFF6FBF93)
    val Warn = Color(0xFFE0B45A)
    val Err = Color(0xFFEE8A77)
}

object GraphiteLight {
    val Head = Color(0xFF161617)
    val HeadInk = Color(0xFFF0F0EE)
    val Bg = Color(0xFFF3F3F1)
    val Surface = Color(0xFFFFFFFF)
    val Sunk = Color(0xFFE7E7E4)
    val Line = Color(0xFFDADAD6)
    val Ink = Color(0xFF161617)
    val Ink2 = Color(0xFF5C5C61)
    val Accent = Color(0xFF1D1D1F)
    val AccentInk = Color(0xFFFFFFFF)
    val AccentSoft = Color(0xFFE2E1DC)
    val Ok = Color(0xFF3F7D5B)
    val Warn = Color(0xFF945608)
    val Err = Color(0xFFB3412F)
}

/** Palette „Olive + Sand“ aus dem UI-Entwurf (data-pal="o"). */
object OliveDark {
    val Head = Color(0xFF121109)
    val HeadInk = Color(0xFFF0ECE0)
    val Bg = Color(0xFF201F17)
    val Surface = Color(0xFF2E2C21)
    val Sunk = Color(0xFF12110C)
    val Line = Color(0xFF3C3A2D)
    val Ink = Color(0xFFF0ECE0)
    val Ink2 = Color(0xFFACA796)
    val Accent = Color(0xFFB9C96B)
    val AccentInk = Color(0xFF1A1913)
    val AccentSoft = Color(0xFF323A1C)
    val Ok = Color(0xFF8CC59A)
    val Warn = Color(0xFFE0B45A)
    val Err = Color(0xFFEE8A77)
}

object OliveLight {
    val Head = Color(0xFF2E2C22)
    val HeadInk = Color(0xFFF3EFE4)
    val Bg = Color(0xFFF3EFE4)
    val Surface = Color(0xFFFBF9F3)
    val Sunk = Color(0xFFE8E2D3)
    val Line = Color(0xFFDDD6C4)
    val Ink = Color(0xFF2A281F)
    val Ink2 = Color(0xFF645F50)
    val Accent = Color(0xFF5B6A2C)
    val AccentInk = Color(0xFFFFFFFF)
    val AccentSoft = Color(0xFFE4E8CC)
    val Ok = Color(0xFF4F7A5A)
    val Warn = Color(0xFF945608)
    val Err = Color(0xFFB3412F)
}

/** Dunkle Schrift auf Board-Farben und Pastellflächen (`#161617` im Entwurf). */
val OnPastel = Color(0xFF161617)
