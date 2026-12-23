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
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.appwidget.cornerRadius
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import de.theo687.deck.DeckApp
import de.theo687.deck.MainActivity
import de.theo687.deck.ui.common.boardColor
import de.theo687.deck.ui.common.dayOfMonth
import de.theo687.deck.ui.common.monthShort
import de.theo687.deck.ui.common.relDay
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

    private companion object { const val MAX_ITEMS = 4 }
}

class DeckTasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DeckTasksWidget()
}

private fun color(c: Color) = ColorProvider(c)

/**
 * Aufgaben-Widget im Look des Entwurfs: Graphit-Fläche mit Serifen-losem Titel, darunter Karten mit Kalenderblatt
 * in der Board-Farbe. Überfälliges ist rot. Antippen öffnet die App.
 */
@androidx.compose.runtime.Composable
private fun WidgetContent(items: List<TaskItem>, signedIn: Boolean) {
    val today = LocalDate.now().toEpochDay()
    val late = items.count { it.group == TaskGroup.Overdue }
    Column(
        GlanceModifier.fillMaxSize().background(color(GraphiteDark.Bg)).cornerRadius(28.dp).padding(10.dp)
            .clickable(actionStartActivity(Intent(LocalContext.current, MainActivity::class.java))),
    ) {
        Row(GlanceModifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
            Text("Aufgaben", style = TextStyle(color = color(GraphiteDark.Ink), fontSize = 20.sp, fontWeight = FontWeight.Medium))
            Spacer(GlanceModifier.defaultWeight())
            if (signedIn && items.isNotEmpty()) Text(
                if (late > 0) "$late überfällig" else "${items.size} offen",
                style = TextStyle(color = color(if (late > 0) GraphiteDark.Err else GraphiteDark.Ink2), fontSize = 13.sp, fontWeight = FontWeight.Medium),
            )
        }
        when {
            !signedIn -> Text("Bitte in der App anmelden.", style = TextStyle(color = color(GraphiteDark.Ink2), fontSize = 13.sp), modifier = GlanceModifier.padding(10.dp))
            items.isEmpty() -> Text("Alles erledigt", style = TextStyle(color = color(GraphiteDark.Ink2), fontSize = 14.sp), modifier = GlanceModifier.padding(10.dp))
            else -> items.forEach { t -> TaskCard(t, today) }
        }
    }
}

@androidx.compose.runtime.Composable
private fun TaskCard(t: TaskItem, today: Long) {
    val overdue = t.group == TaskGroup.Overdue
    val board = boardColor(t.boardColor, t.boardId.toInt())
    val ink = Color(0xFF161617)
    Row(
        GlanceModifier.fillMaxWidth().padding(bottom = 6.dp),
    ) {
        Row(
            GlanceModifier.fillMaxWidth().background(color(GraphiteDark.Surface)).cornerRadius(18.dp).padding(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                GlanceModifier.width(48.dp).height(52.dp).background(color(if (overdue) GraphiteDark.Err else board)).cornerRadius(11.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (t.dueEpochDay != null) {
                    Text(dayOfMonth(t.dueEpochDay).toString(), style = TextStyle(color = color(if (overdue) GraphiteDark.Bg else ink), fontSize = 22.sp, fontWeight = FontWeight.Bold))
                    Text(monthShort(t.dueEpochDay), style = TextStyle(color = color(if (overdue) GraphiteDark.Bg else ink), fontSize = 11.sp, fontWeight = FontWeight.Medium))
                } else Text("–", style = TextStyle(color = color(ink), fontSize = 20.sp, fontWeight = FontWeight.Bold))
            }
            Column(GlanceModifier.padding(start = 12.dp).defaultWeight()) {
                Text(t.title, maxLines = 1, style = TextStyle(color = color(GraphiteDark.Ink), fontSize = 15.sp, fontWeight = FontWeight.Medium))
                val sub = listOfNotNull(t.dueEpochDay?.takeIf { it - today <= 1 }?.let { relDay(it, today) }, t.boardTitle).joinToString(", ")
                Text(sub, maxLines = 1, style = TextStyle(color = color(if (overdue) GraphiteDark.Err else GraphiteDark.Ink2), fontSize = 12.sp))
            }
        }
    }
}
