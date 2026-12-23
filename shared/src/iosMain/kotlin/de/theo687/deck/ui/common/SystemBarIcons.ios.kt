package de.theo687.deck.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Setzt die Swift-Hülle, weil die Statusleiste dem UIViewController gehört. */
internal var statusBarListener: ((Boolean) -> Unit)? = null

@Composable
actual fun SystemBarIcons(top: Color, bottom: Color) {
    SideEffect { statusBarListener?.invoke(top.luminance() > 0.5f) }
}
