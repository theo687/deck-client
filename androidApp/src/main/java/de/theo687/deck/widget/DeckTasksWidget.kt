package de.theo687.deck.widget

import de.theo687.deck.data.DueDay
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import de.theo687.deck.DeckApp
import de.theo687.deck.MainActivity
import de.theo687.deck.data.Account
import de.theo687.deck.R
import de.theo687.deck.ui.common.boardColor
import de.theo687.deck.ui.common.dayOfMonth
import de.theo687.deck.ui.common.monthShort
import de.theo687.deck.ui.common.relDay
import de.theo687.deck.ui.common.weekStart
import de.theo687.deck.ui.common.weekdayShort
import de.theo687.deck.ui.tasks.TaskGroup
import de.theo687.deck.ui.tasks.TaskItem
import de.theo687.deck.ui.tasks.buildTasks
import de.theo687.deck.ui.theme.Tokens

private val Small = DpSize(110.dp, 110.dp)
private val Medium = DpSize(250.dp, 200.dp)
private val Large = DpSize(250.dp, 320.dp)

/** Aufgaben-Widget nach dem Entwurf: klein die nächste Karte auf dem Stapel, mittel die Liste, groß mit Woche. */
class DeckTasksWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(Small, Medium, Large))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as DeckApp
        val initial = state(context, app)
        provideContent {
            val s = liveWidgetData(initial) { state(context, app) }
            WidgetContent(s.tokens, s.data, signedIn = s.data != null)
        }
    }

    private suspend fun state(context: Context, app: DeckApp): TasksState {
        val account = app.accounts.active()
        return TasksState(widgetTokens(context), account?.let { load(app, it) })
    }

    private suspend fun load(app: DeckApp, account: Account): TasksData {
        val dao = app.accounts.dao(account.slot)
        val me = account.name
        val today = DueDay.today()
        val groups = buildTasks(app.accounts.look(account.slot).recolor(dao.taskRowsOnce()), dao.allAssignees(), setOf(me), today)
        val open = groups.filterKeys { it != TaskGroup.Done }.values.flatten()
        val undoId = undoCandidate(app)
        val undo = undoId?.let { id -> groups[TaskGroup.Done].orEmpty().firstOrNull { it.cardId == id } }
        val list = if (undo == null) open else {
            val at = open.indexOfFirst { (it.dueEpochDay ?: Long.MAX_VALUE) > (undo.dueEpochDay ?: Long.MAX_VALUE) }.let { if (it < 0) open.size else it }
            open.toMutableList().apply { add(at, undo) }
        }
        return TasksData(list, undo?.cardId, today)
    }
}

private data class TasksState(val tokens: Tokens, val data: TasksData?)

private data class TasksData(val items: List<TaskItem>, val undoId: Long?, val today: Long)

class DeckTasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DeckTasksWidget()
}

@Composable
private fun WidgetContent(t: Tokens, data: TasksData?, signedIn: Boolean) {
    val size = LocalSize.current
    val open = data?.items.orEmpty().filter { it.cardId != data?.undoId }
    val openIntent = actionStartActivity(Intent(LocalContext.current, MainActivity::class.java))
    when {
        !signedIn || data == null -> Shell(t, openIntent) {
            Text(
                "Bitte in der App anmelden.", style = TextStyle(color = color(t.ink2), fontSize = 14.sp),
                modifier = GlanceModifier.padding(16.dp),
            )
        }
        size.height < 150.dp || size.width < 200.dp -> SmallCard(t, open, data, openIntent)
        else -> Shell(t, openIntent) { ListContent(t, data, open, large = size.height >= 290.dp) }
    }
}

@Composable
private fun Shell(t: Tokens, action: androidx.glance.action.Action, content: @Composable () -> Unit) {
    Column(GlanceModifier.fillMaxSize().background(color(t.bg)).cornerRadius(28.dp).clickable(action)) { content() }
}

/** Klein: nur die nächste Karte, obenauf auf einem Stapel. */
@Composable
private fun SmallCard(t: Tokens, open: List<TaskItem>, data: TasksData, openIntent: androidx.glance.action.Action) {
    val x = open.firstOrNull()
    val edges = minOf(open.size - 1, 5).coerceAtLeast(0)
    val late = x?.group == TaskGroup.Overdue
    val face = if (x == null) boardColor(null, 3) else if (late) t.err else boardColor(x.boardColor, x.boardId.toInt())
    Column(GlanceModifier.fillMaxSize().padding(2.dp)) {
        Box(GlanceModifier.fillMaxWidth().defaultWeight().background(color(face)).cornerRadius(28.dp).clickable(openIntent)) {
            Column(GlanceModifier.fillMaxSize().padding(15.dp), verticalAlignment = Alignment.Vertical.Top) {
                if (x == null) {
                    Text("Alles erledigt", style = TextStyle(color = color(OnBoard), fontSize = 20.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val due = x.dueEpochDay
                        if (due != null) {
                            Text(dayOfMonth(due).toString(), style = TextStyle(color = color(OnBoard), fontSize = 44.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium))
                            Spacer(GlanceModifier.width(8.dp))
                            Column {
                                Text(weekdayShort(due), style = TextStyle(color = color(OnBoard), fontSize = 13.sp, fontWeight = FontWeight.Medium))
                                Text(monthShort(due), style = TextStyle(color = color(OnBoard), fontSize = 13.sp, fontWeight = FontWeight.Medium))
                            }
                        } else Text("Ohne Frist", style = TextStyle(color = color(OnBoard), fontSize = 14.sp, fontWeight = FontWeight.Medium))
                    }
                    Spacer(GlanceModifier.defaultWeight())
                    Text(
                        x.dueEpochDay?.let { relDay(it, data.today) } ?: x.boardTitle,
                        maxLines = 1, style = TextStyle(color = color(OnBoard), fontSize = 12.sp, fontWeight = FontWeight.Medium),
                    )
                    Text(x.title, maxLines = 2, style = TextStyle(color = color(OnBoard), fontSize = 15.sp, fontWeight = FontWeight.Medium))
                }
            }
            if (x != null) Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
                TickButton(x.cardId, Color(0xFF161617))
            }
        }
        for (k in 1..edges) {
            Box(GlanceModifier.fillMaxWidth().padding(horizontal = (k * 2).dp)) {
                Spacer(GlanceModifier.fillMaxWidth().height(5.dp).background(color(androidx.compose.ui.graphics.lerp(face, Color(0xFF121213), 0.42f))).cornerRadius(6.dp))
            }
        }
    }
}

@Composable
private fun TickButton(cardId: Long, tint: Color) {
    Box(
        GlanceModifier.size(48.dp).clickable(actionRunCallback<TickAction>(actionParametersOf(CardIdKey to cardId))),
        contentAlignment = Alignment.Center,
    ) { Image(ImageProvider(R.drawable.widget_tick), "Als erledigt markieren", GlanceModifier.size(28.dp), colorFilter = ColorFilter.tint(color(tint))) }
}

@Composable
private fun ListContent(t: Tokens, data: TasksData, open: List<TaskItem>, large: Boolean) {
    val late = open.count { it.group == TaskGroup.Overdue }
    val soon = open.count { it.dueEpochDay == data.today + 1 }
    Row(GlanceModifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp), verticalAlignment = Alignment.Bottom) {
        Text("Aufgaben", style = TextStyle(color = color(t.ink), fontSize = 25.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium))
        Spacer(GlanceModifier.defaultWeight())
        val sub = when {
            late > 0 -> "$late überfällig" + if (soon > 0) ", $soon morgen" else ""
            else -> "${open.size} offen"
        }
        Text(sub, style = TextStyle(color = color(if (late > 0) t.err else t.ink2), fontSize = 14.sp, fontWeight = FontWeight.Medium))
    }
    if (large) Week(t, open, data.today)
    Column(GlanceModifier.fillMaxWidth().padding(horizontal = 10.dp)) {
        if (data.items.isEmpty()) {
            Text("Alles erledigt", style = TextStyle(color = color(t.ink), fontSize = 23.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium), modifier = GlanceModifier.padding(start = 10.dp, top = 12.dp))
            Text("Neue Aufgaben erscheinen hier von selbst.", style = TextStyle(color = color(t.ink2), fontSize = 13.sp), modifier = GlanceModifier.padding(start = 10.dp, top = 4.dp))
        }
        data.items.take(if (large) 5 else 3).forEach { TaskRowItem(t, it, data) }
    }
}

@Composable
private fun Week(t: Tokens, open: List<TaskItem>, today: Long) {
    val start = weekStart(today)
    Row(GlanceModifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 10.dp)) {
        for (i in 0..6) {
            val day = start + i
            val q = open.filter { it.dueEpochDay == day }.take(3)
            Column(
                GlanceModifier.defaultWeight().height(66.dp).padding(top = 6.dp).let { if (day == today) it.background(color(t.line)).cornerRadius(14.dp) else it },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(weekdayShort(day), style = TextStyle(color = color(t.ink2), fontSize = 12.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center))
                Text(dayOfMonth(day).toString(), style = TextStyle(color = color(t.ink), fontSize = 20.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center))
                Spacer(GlanceModifier.height(3.dp))
                q.forEach { Spacer(GlanceModifier.width(20.dp).height(4.dp).background(color(boardColor(it.boardColor, it.boardId.toInt()))).cornerRadius(2.dp)); Spacer(GlanceModifier.height(2.dp)) }
            }
        }
    }
}

@Composable
private fun TaskRowItem(t: Tokens, item: TaskItem, data: TasksData) {
    if (item.cardId == data.undoId) {
        Row(
            GlanceModifier.fillMaxWidth().height(66.dp).background(color(t.surface)).cornerRadius(18.dp).padding(start = 18.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(ImageProvider(R.drawable.widget_check), null, GlanceModifier.size(22.dp), colorFilter = ColorFilter.tint(color(t.ok)))
            Spacer(GlanceModifier.width(10.dp))
            Text("Erledigt", style = TextStyle(color = color(t.ink2), fontSize = 15.sp, fontWeight = FontWeight.Bold))
            Spacer(GlanceModifier.defaultWeight())
            Box(
                GlanceModifier.height(48.dp).padding(horizontal = 14.dp).clickable(actionRunCallback<UndoAction>(actionParametersOf(CardIdKey to item.cardId))),
                contentAlignment = Alignment.Center,
            ) { Text("Rückgängig", style = TextStyle(color = color(t.ink), fontSize = 15.sp, fontWeight = FontWeight.Bold)) }
        }
    } else {
        val overdue = item.group == TaskGroup.Overdue
        val board = boardColor(item.boardColor, item.boardId.toInt())
        val due = item.dueEpochDay
        val soon = due != null && due - data.today in 0..1
        Row(
            GlanceModifier.fillMaxWidth().height(66.dp).background(color(t.surface)).cornerRadius(18.dp).padding(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                GlanceModifier.width(48.dp).height(52.dp).background(color(if (overdue) t.err else board)).cornerRadius(11.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val ink = if (overdue) t.bg else OnBoard
                if (due != null) {
                    Text(dayOfMonth(due).toString(), style = TextStyle(color = color(ink), fontSize = 24.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium))
                    Text(monthShort(due), style = TextStyle(color = color(ink), fontSize = 11.sp, fontWeight = FontWeight.Medium))
                } else Text("–", style = TextStyle(color = color(ink), fontSize = 20.sp, fontWeight = FontWeight.Bold))
            }
            Column(GlanceModifier.padding(start = 12.dp).defaultWeight()) {
                Text(item.title, maxLines = 1, style = TextStyle(color = color(t.ink), fontSize = 15.sp, fontWeight = FontWeight.Medium))
                val sub = listOfNotNull(item.dueEpochDay?.takeIf { it - data.today <= 1 }?.let { relDay(it, data.today) }, item.boardTitle).joinToString(", ")
                Text(sub, maxLines = 1, style = TextStyle(color = color(if (overdue) t.err else if (soon) t.warn else t.ink2), fontSize = 12.sp, fontWeight = if (overdue || soon) FontWeight.Bold else FontWeight.Normal))
            }
            TickButton(item.cardId, t.ink2)
        }
    }
    Spacer(GlanceModifier.height(6.dp))
}
