package de.theo687.deck.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/** iOS kennt keine Zurück-Taste: Die Wischgeste vom Rand ruft den zuletzt angemeldeten Handler auf. */
internal object BackDispatcher {
    private val handlers = mutableListOf<() -> Unit>()

    fun add(handler: () -> Unit) { handlers.add(handler) }
    fun remove(handler: () -> Unit) { handlers.remove(handler) }
    fun back() { handlers.lastOrNull()?.invoke() }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val current by rememberUpdatedState(onBack)
    DisposableEffect(enabled) {
        val handler: () -> Unit = { current() }
        if (enabled) BackDispatcher.add(handler)
        onDispose { BackDispatcher.remove(handler) }
    }
}
