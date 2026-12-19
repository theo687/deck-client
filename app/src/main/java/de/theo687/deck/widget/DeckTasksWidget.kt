package de.theo687.deck.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import de.theo687.deck.DeckApp
import de.theo687.deck.MainActivity
import de.theo687.deck.ui.common.formatDay
import de.theo687.deck.ui.tasks.TaskGroup
import de.theo687.deck.ui.tasks.TaskItem
import de.theo687.deck.ui.tasks.buildTasks
import de.theo687.deck.ui.theme.GraphiteDark
import java.time.LocalDate

/** Homescreen-Widget: die nächsten offenen, mir zugewiesenen Aufgaben (Graphit, dunkel). */
class DeckTasksWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as DeckApp
        val me = app.credentialStore.load()?.loginName
        val items = if (me == null) emptyList() else loadOpenTasks(app, me)
        provideContent { WidgetContent(items, signedIn = me != null) }
    }

    private suspend fun loadOpenTasks(app: DeckApp, me: String): List<TaskItem> {
        val dao = app.database.dao()
        val groups = buildTasks(dao.taskRowsOnce(), dao.allAssignees(), setOf(me), LocalDate.now().toEpochDay())
        return groups.filterKeys { it != TaskGroup.Done }.values.flatten().take(MAX_ITEMS)
    }

    private companion object { const val MAX_ITEMS = 5 }
}

class DeckTasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DeckTasksWidget()
}

private fun color(c: Color) = ColorProvider(c)

@androidx.compose.runtime.Composable
private fun WidgetContent(items: List<TaskItem>, signedIn: Boolean) {
    Column(
        GlanceModifier.fillMaxSize().background(color(GraphiteDark.Surface)).padding(14.dp)
            .clickable(actionStartActivity(Intent(LocalContext.current, MainActivity::class.java))),
    ) {
        Text("Meine Aufgaben", style = TextStyle(color = color(GraphiteDark.Accent), fontSize = 15.sp, fontWeight = FontWeight.Bold))
        when {
            !signedIn -> Text("Bitte in der App anmelden.", style = TextStyle(color = color(GraphiteDark.Ink2), fontSize = 13.sp), modifier = GlanceModifier.padding(top = 8.dp))
            items.isEmpty() -> Text("Nichts offen. 🎉", style = TextStyle(color = color(GraphiteDark.Ink2), fontSize = 13.sp), modifier = GlanceModifier.padding(top = 8.dp))
            else -> items.forEach { t ->
                Column(GlanceModifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text(t.title, maxLines = 1, style = TextStyle(color = color(GraphiteDark.Ink), fontSize = 14.sp, fontWeight = FontWeight.Medium))
                    val due = t.dueEpochDay?.let { formatDay(it) }
                    val overdue = t.group == TaskGroup.Overdue
                    Text(
                        listOfNotNull(t.boardTitle, due).joinToString(" · "),
                        maxLines = 1,
                        style = TextStyle(color = color(if (overdue) GraphiteDark.Err else GraphiteDark.Ink2), fontSize = 12.sp),
                    )
                }
            }
        }
    }
}
