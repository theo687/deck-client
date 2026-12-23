package de.theo687.deck.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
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
import androidx.glance.text.TextStyle
import de.theo687.deck.DeckApp
import de.theo687.deck.MainActivity
import de.theo687.deck.R
import de.theo687.deck.ui.common.boardColor
import de.theo687.deck.ui.theme.Tokens

private val Narrow = DpSize(110.dp, 110.dp)
private val Wide = DpSize(250.dp, 110.dp)

internal fun boardPrefKey(appWidgetId: Int) = "widget_board_$appWidgetId"

/** Konto, aus dem das gewählte Board stammt; das Widget bleibt auch nach einem Kontowechsel dabei. */
internal fun accountPrefKey(appWidgetId: Int) = "widget_account_$appWidgetId"

private data class BoardData(val title: String, val color: Color, val open: Int, val perStack: List<Int>, val boardId: Long, val slot: Int)

private data class BoardState(val tokens: Tokens, val data: BoardData?, val signedIn: Boolean)

/** Board-Widget nach dem Entwurf: ein gewähltes Board als Stapel mit Mini-Board, das Plus legt gleich eine Karte an. */
class DeckBoardWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(Narrow, Wide))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as DeckApp
        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val initial = state(context, app, widgetId)
        provideContent {
            val s = liveWidgetData(initial) { state(context, app, widgetId) }
            Content(s.tokens, s.data, s.signedIn, widgetId)
        }
    }

    private suspend fun state(context: Context, app: DeckApp, widgetId: Int): BoardState {
        val boardId = app.meta.getLong(boardPrefKey(widgetId), -1L)
        val slot = app.meta.getInt(accountPrefKey(widgetId), 0)
        val signedIn = app.accounts.active() != null
        val data = if (boardId < 0 || app.accounts.find(slot) == null) null else load(app, slot, boardId)
        return BoardState(widgetTokens(context), data, signedIn)
    }

    private suspend fun load(app: DeckApp, slot: Int, boardId: Long): BoardData? {
        val dao = app.accounts.dao(slot)
        val boards = app.accounts.look(slot).apply(dao.allBoards().sortedBy { it.title.lowercase() })
        val board = boards.firstOrNull { it.id == boardId } ?: return null
        val stacks = dao.allStacks().filter { it.boardId == boardId }.sortedBy { it.position }
        val cards = dao.allCards().filter { it.boardId == boardId }
        val perStack = stacks.take(3).map { s -> cards.count { it.stackId == s.id } }
        return BoardData(board.title, boardColor(board.color, boards.indexOf(board)), cards.count { !it.done }, perStack, boardId, slot)
    }
}

class DeckBoardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DeckBoardWidget()
}

private fun boardIntent(context: Context, slot: Int, boardId: Long, newCard: Boolean) =
    Intent(context, MainActivity::class.java)
        .setData(Uri.parse("deck://board/$slot/$boardId/${if (newCard) "new" else "open"}"))
        .putExtra(MainActivity.EXTRA_ACCOUNT, slot)
        .putExtra(MainActivity.EXTRA_BOARD_ID, boardId)
        .putExtra(MainActivity.EXTRA_NEW_CARD, newCard)

@Composable
private fun Content(t: Tokens, d: BoardData?, signedIn: Boolean, widgetId: Int) {
    val context = LocalContext.current
    val wide = LocalSize.current.width >= 200.dp
    if (d == null) {
        // Angemeldet ohne Board: Ein Tipp öffnet direkt die Auswahl, falls der Launcher sie übersprungen hat.
        val target = if (!signedIn) Intent(context, MainActivity::class.java) else
            Intent(context, BoardWidgetConfigActivity::class.java)
                .setData(Uri.parse("deck://widget/$widgetId"))
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        Column(
            GlanceModifier.fillMaxSize().background(color(t.bg)).cornerRadius(28.dp).padding(16.dp).clickable(actionStartActivity(target)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (signedIn) "Board wählen" else "Bitte anmelden", style = TextStyle(color = color(t.ink), fontSize = 18.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium))
            Text(if (signedIn) "Hier tippen, um ein Board auszuwählen." else "Melde dich in der App an.", style = TextStyle(color = color(t.ink2), fontSize = 12.sp))
        }
        return
    }
    val edges = minOf(maxOf(d.open - 1, 0), if (wide) 7 else 5)
    val edge = lerp(d.color, Color(0xFF121213), 0.42f)
    Column(GlanceModifier.fillMaxSize().padding(2.dp)) {
        Box(GlanceModifier.fillMaxWidth().defaultWeight().background(color(d.color)).cornerRadius(28.dp).clickable(actionStartActivity(boardIntent(context, d.slot, d.boardId, false)))) {
            Column(GlanceModifier.fillMaxSize().padding(start = 15.dp, top = 13.dp, end = 15.dp, bottom = 12.dp)) {
                Text(
                    d.title, maxLines = 2, modifier = GlanceModifier.padding(end = if (wide) 70.dp else 44.dp),
                    style = TextStyle(color = color(OnBoard), fontSize = if (wide) 26.sp else 20.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium),
                )
                Spacer(GlanceModifier.defaultWeight())
                Row(GlanceModifier.fillMaxWidth().padding(end = 58.dp)) {
                    d.perStack.forEachIndexed { i, n ->
                        Column(GlanceModifier.defaultWeight().padding(end = if (i < d.perStack.lastIndex) 7.dp else 0.dp)) {
                            repeat(minOf(n, 5)) {
                                Spacer(GlanceModifier.fillMaxWidth().height(3.5.dp).background(color(OnBoard.copy(alpha = if (i == 2) 0.32f else 1f))).cornerRadius(2.dp))
                                Spacer(GlanceModifier.height(3.dp))
                            }
                        }
                    }
                }
            }
            Box(GlanceModifier.fillMaxSize().padding(top = 12.dp, end = 16.dp), contentAlignment = Alignment.TopEnd) {
                Text(d.open.toString(), style = TextStyle(color = color(OnBoard), fontSize = if (wide) 40.sp else 30.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium))
            }
            Box(GlanceModifier.fillMaxSize().padding(end = 10.dp, bottom = 10.dp), contentAlignment = Alignment.BottomEnd) {
                Box(
                    GlanceModifier.size(48.dp).background(color(OnBoard)).cornerRadius(15.dp).clickable(actionStartActivity(boardIntent(context, d.slot, d.boardId, true))),
                    contentAlignment = Alignment.Center,
                ) { Image(ImageProvider(R.drawable.widget_plus), "Neue Karte in ${d.title}", GlanceModifier.size(24.dp), colorFilter = ColorFilter.tint(color(Color.White))) }
            }
        }
        for (k in 1..edges) {
            Box(GlanceModifier.fillMaxWidth().padding(horizontal = (k * 2).dp)) {
                Spacer(GlanceModifier.fillMaxWidth().height(5.dp).background(color(edge)).cornerRadius(6.dp))
            }
        }
    }
}
