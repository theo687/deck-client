package de.theo687.deck.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Systemleisten-Symbole passend zur Farbe darunter (dunkle Symbole auf hellen Boardfarben). */
@Composable
expect fun SystemBarIcons(top: Color, bottom: Color)
