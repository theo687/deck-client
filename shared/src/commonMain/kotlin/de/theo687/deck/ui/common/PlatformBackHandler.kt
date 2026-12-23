package de.theo687.deck.ui.common

import androidx.compose.runtime.Composable

/** System-Zurück (Android). Auf iOS gibt es keine Zurück-Taste; die Screens haben eigene Zurück-Knöpfe. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
