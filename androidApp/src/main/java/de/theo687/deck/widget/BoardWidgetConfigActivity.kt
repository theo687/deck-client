package de.theo687.deck.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import de.theo687.deck.DeckApp
import de.theo687.deck.ui.common.boardColor
import de.theo687.deck.ui.theme.DeckTheme
import de.theo687.deck.ui.theme.OnPastel
import de.theo687.deck.ui.theme.ThemeMode
import kotlinx.coroutines.launch

/** Auswahl des Boards beim Anlegen des Board-Widgets. */
class BoardWidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        val app = application as DeckApp
        val settings = app.settings.load()
        setContent {
            val scope = rememberCoroutineScope()
            val boards by produceState(emptyList<de.theo687.deck.data.local.BoardEntity>()) {
                value = app.database.dao().allBoards().sortedBy { it.title.lowercase() }
            }
            DeckTheme(mode = runCatching { ThemeMode.valueOf(settings.themeMode) }.getOrDefault(ThemeMode.Dark), palette = settings.palette) {
                Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
                    Text("Welches Board?", style = MaterialTheme.typography.headlineLarge.copy(fontSize = 34.sp), modifier = Modifier.padding(20.dp))
                    if (boards.isEmpty()) Text("Noch keine Boards. Öffne zuerst die App und melde dich an.", modifier = Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                        itemsIndexed(boards) { i, b ->
                            Text(
                                b.title, color = OnPastel, fontSize = 22.sp, style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp)).background(boardColor(b.color, i))
                                    .clickable {
                                        app.meta.edit().putLong(boardPrefKey(widgetId), b.id).apply()
                                        scope.launch {
                                            DeckBoardWidget().update(this@BoardWidgetConfigActivity, GlanceAppWidgetManager(this@BoardWidgetConfigActivity).getGlanceIdBy(widgetId))
                                            setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
                                            finish()
                                        }
                                    }.heightIn(min = 72.dp).padding(horizontal = 18.dp, vertical = 22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
