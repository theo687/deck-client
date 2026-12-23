package de.theo687.deck.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import androidx.glance.unit.ColorProvider
import de.theo687.deck.DeckApp
import de.theo687.deck.ui.theme.Tokens
import de.theo687.deck.ui.theme.baseTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal fun color(c: Color) = ColorProvider(c)

/** Farben des Widgets: gleiche Palette und gleicher Modus wie die App (ohne eigene Farbanpassungen). */
internal fun widgetTokens(context: Context): Tokens {
    val app = context.applicationContext as DeckApp
    val s = app.settings.load()
    val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val dark = when (s.themeMode) { "Light" -> false; "System" -> night; else -> true }
    return baseTokens(dark, s.palette)
}

/** Dunkle Schrift auf Board-Farben (wie `#161617` im Entwurf). */
internal val OnBoard = Color(0xFF161617)

internal val CardIdKey = ActionParameters.Key<Long>("deck.card_id")

private const val UNDO_MS = 4000L
private const val PREF_DONE = "widget_done_card"
private const val PREF_DONE_AT = "widget_done_at"

/** Karte, die gerade per Widget abgehakt wurde und noch rückgängig gemacht werden kann. */
internal fun undoCandidate(app: DeckApp): Long? {
    val id = app.meta.getLong(PREF_DONE, -1L)
    val at = app.meta.getLong(PREF_DONE_AT, 0L)
    return id.takeIf { it > 0 && System.currentTimeMillis() - at < UNDO_MS + 1500 }
}

private val widgetRevision = MutableStateFlow(0)

/**
 * Daten eines Widgets innerhalb von `provideContent`. Glance startet `provideGlance` bei einer laufenden Sitzung
 * nicht neu; was davor geladen wurde, bliebe also stehen. Jede neue Revision lädt deshalb in der Composition nach.
 */
@Composable
internal fun <T> liveWidgetData(initial: T, load: suspend () -> T): T {
    val revision by widgetRevision.collectAsState()
    var data by remember { mutableStateOf(initial) }
    LaunchedEffect(revision) { data = load() }
    return data
}

/** Alle Widgets neu laden. Nach jeder Änderung an Daten, Einstellungen oder Board-Auswahl aufrufen. */
internal suspend fun updateWidgets(context: Context) {
    widgetRevision.update { it + 1 }
    DeckTasksWidget().updateAll(context)
    DeckBoardWidget().updateAll(context)
}

/** Abhaken im Widget: Karte nach „Erledigt“ verschieben, vier Sekunden Rückgängig anbieten, dann abgleichen. */
class TickAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as DeckApp
        val cardId = parameters[CardIdKey] ?: return
        val credentials = app.credentialStore.load() ?: return
        val repo = app.repository(credentials)
        runCatching { repo.toggleDone(cardId) }.getOrNull() ?: return
        val stamp = System.currentTimeMillis()
        app.meta.edit().putLong(PREF_DONE, cardId).putLong(PREF_DONE_AT, stamp).apply()
        updateWidgets(context)
        delay(UNDO_MS)
        if (app.meta.getLong(PREF_DONE_AT, 0L) == stamp) {
            app.meta.edit().remove(PREF_DONE).remove(PREF_DONE_AT).apply()
            runCatching { repo.flushQueue() }
            updateWidgets(context)
        }
    }
}

class UndoAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as DeckApp
        val cardId = parameters[CardIdKey] ?: return
        val credentials = app.credentialStore.load() ?: return
        app.meta.edit().remove(PREF_DONE).remove(PREF_DONE_AT).apply()
        runCatching { app.repository(credentials).toggleDone(cardId) }
        updateWidgets(context)
    }
}
