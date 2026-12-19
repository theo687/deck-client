package de.theo687.deck.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.ui.theme.DeckTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormat = DateTimeFormatter.ofPattern("d. MMM", Locale.GERMAN)

/** „24. Dez.“ wie im Entwurf; mit [relativeTo] zusätzlich „Heute“/„Morgen“. */
fun formatDay(epochDay: Long, relativeTo: Long? = null): String {
    if (relativeTo != null) {
        when (epochDay - relativeTo) {
            0L -> return "Heute"
            1L -> return "Morgen"
        }
    }
    return LocalDate.ofEpochDay(epochDay).format(dayFormat)
}

/** Initialen für Avatare: „Lena Meier“ → „LM“, „theo“ → „TH“. */
fun initials(name: String): String {
    val parts = name.trim().split(" ", "-", "_", ".").filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}

@Composable
fun DeckIcon(@DrawableRes id: Int, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurface, size: Dp = 22.dp, description: String? = null) {
    androidx.compose.material3.Icon(
        painter = painterResource(id),
        contentDescription = description,
        tint = tint,
        modifier = modifier.size(size),
    )
}

/** Runder Avatar mit Initialen; [small] = überlappende Variante (26 dp) für Karten. */
@Composable
fun Avatar(text: String, modifier: Modifier = Modifier, small: Boolean = false, container: Color = DeckTheme.colors.accentSoft, content: Color = MaterialTheme.colorScheme.primary) {
    val s = if (small) 26.dp else 36.dp
    Box(
        modifier.size(s).clip(CircleShape).background(container)
            .then(if (small) Modifier.border(2.dp, MaterialTheme.colorScheme.surface, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = content, fontSize = if (small) 11.sp else 13.sp, fontWeight = FontWeight.SemiBold) }
}

/** Runde Icon-Taste (44 dp Touch-Ziel). */
@Composable
fun IconBtn(@DrawableRes icon: Int, description: String, tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { DeckIcon(icon, tint = tint) }
}

/**
 * Grundgerüst der Hauptseiten aus dem Entwurf: dunkle Kopfzeile mit Serifen-Titel, optional Meta-Zeilen,
 * darunter die Inhaltsfläche mit abgerundeten oberen Ecken (28 dp).
 */
@Composable
fun HeaderScaffold(
    title: String,
    modifier: Modifier = Modifier,
    navIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    header: @Composable ColumnScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val c = DeckTheme.colors
    Column(modifier.fillMaxSize().background(c.head).statusBarsPadding()) {
        Row(Modifier.padding(start = if (navIcon != null) 8.dp else 20.dp, end = 20.dp, top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            navIcon?.invoke()
            Text(title, style = MaterialTheme.typography.headlineLarge, color = c.headInk, maxLines = 1, modifier = Modifier.weight(1f).padding(start = if (navIcon != null) 4.dp else 0.dp))
            actions()
        }
        header()
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(MaterialTheme.colorScheme.background)) { content() }
    }
}

/** Meta-Zeile in der Kopfzeile: Symbol + Text (hell, leicht abgedunkelt). */
@Composable
fun HeaderMeta(@DrawableRes icon: Int, text: String) {
    val c = DeckTheme.colors
    Row(Modifier.padding(horizontal = 20.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DeckIcon(icon, tint = c.headInk, size = 17.dp, modifier = Modifier.alpha(0.82f))
        Text(text, color = c.headInk.copy(alpha = 0.82f), fontSize = 13.5.sp)
    }
}

/** Umriss-Taste auf der Kopfzeile („Filter“, „Mitglieder“). */
@Composable
fun HeaderPill(text: String, onClick: () -> Unit, selected: Boolean = false) {
    val c = DeckTheme.colors
    Box(
        Modifier.height(44.dp).clip(RoundedCornerShape(99.dp))
            .background(if (selected) c.headInk else Color.Transparent)
            .border(BorderStroke(1.5.dp, c.headInk.copy(alpha = 0.45f)), RoundedCornerShape(99.dp))
            .clickable(onClick = onClick).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (selected) c.head else c.headInk, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
}

/** Karte mit Schatten, 20 dp Radius – Grundform für Boards, Karten und Aufgaben. */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun DeckCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, onLongClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Box(
        modifier.fillMaxWidth().shadow(3.dp, shape, clip = false).clip(shape).background(MaterialTheme.colorScheme.surface)
            .then(if (onClick != null) Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick) else Modifier),
    ) { content() }
}

/** Leer- und Fehlerzustand: großes Symbol im Akzent, Serifen-Titel, kurzer Hinweis, optional Aktion. */
@Composable
fun StateBlock(@DrawableRes icon: Int, title: String, text: String? = null, action: Pair<String, () -> Unit>? = null) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 50.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DeckIcon(icon, tint = MaterialTheme.colorScheme.primary, size = 56.dp)
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
        if (text != null) Text(text, color = DeckTheme.colors.ink2, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        if (action != null) PrimaryButton(action.first, action.second, Modifier.widthIn(min = 200.dp))
    }
}

/** Ladezustand: pulsierende Platzhalter-Karten. */
@Composable
fun Skeletons(count: Int = 3) {
    val t = rememberInfiniteTransition(label = "skeleton")
    val a by t.animateFloat(0.4f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "alpha")
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        repeat(count) {
            Box(Modifier.fillMaxWidth().height(84.dp).alpha(a).clip(MaterialTheme.shapes.medium).background(DeckTheme.colors.sunk))
            androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
        }
    }
}

/** Haupt-Button: Akzentfläche, 52 dp hoch, 16 dp Radius. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    androidx.compose.material3.Button(
        onClick = onClick, enabled = enabled,
        modifier = modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(16.dp),
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}

/** Kleine Gruppenüberschrift („Überfällig“, „Heute“) – 13 sp, halbfett, Zweittext. */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier, color: Color = DeckTheme.colors.ink2) {
    Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = modifier.padding(top = 18.dp, bottom = 8.dp))
}

/** Label-Pille auf Karten. */
@Composable
fun LabelPill(text: String) {
    Text(
        text, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = DeckTheme.colors.ink2,
        modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(DeckTheme.colors.sunk).padding(horizontal = 10.dp, vertical = 3.dp),
    )
}


/** Wisch nach unten zum Aktualisieren; Indikator im Akzent des Themes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefreshBox(refreshing: Boolean, onRefresh: () -> Unit, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = refreshing, onRefresh = onRefresh, modifier = modifier, state = state,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state, isRefreshing = refreshing,
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = MaterialTheme.colorScheme.surface, color = MaterialTheme.colorScheme.primary,
            )
        },
        content = content,
    )
}
