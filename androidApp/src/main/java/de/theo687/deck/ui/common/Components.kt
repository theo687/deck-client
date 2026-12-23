package de.theo687.deck.ui.common

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import de.theo687.deck.R
import de.theo687.deck.ui.theme.DeckTheme
import de.theo687.deck.ui.theme.Fraunces
import de.theo687.deck.ui.theme.OnPastel
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormat = DateTimeFormatter.ofPattern("d. MMM", Locale.GERMAN)

/** „24. Dez.“; mit [relativeTo] zusätzlich „Heute“/„Morgen“. */
fun formatDay(epochDay: Long, relativeTo: Long? = null): String {
    if (relativeTo != null) {
        when (epochDay - relativeTo) {
            0L -> return "Heute"
            1L -> return "Morgen"
        }
    }
    return LocalDate.ofEpochDay(epochDay).format(dayFormat)
}

private val WEEKDAYS_SHORT = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
private val WEEKDAYS_LONG = listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag")
private val MONTHS_SHORT = listOf("Jan", "Feb", "März", "Apr", "Mai", "Juni", "Juli", "Aug", "Sep", "Okt", "Nov", "Dez")

fun weekdayShort(epochDay: Long) = WEEKDAYS_SHORT[LocalDate.ofEpochDay(epochDay).dayOfWeek.value - 1]
fun monthShort(epochDay: Long) = MONTHS_SHORT[LocalDate.ofEpochDay(epochDay).monthValue - 1]
fun dayOfMonth(epochDay: Long) = LocalDate.ofEpochDay(epochDay).dayOfMonth

/** Relative Frist wie im Entwurf: „2 Tage überfällig“, „heute“, „morgen“, „Donnerstag“, „3. Jan“. */
fun relDay(epochDay: Long, today: Long): String {
    val n = (epochDay - today).toInt()
    return when {
        n < 0 -> (if (n == -1) "1 Tag" else "${-n} Tage") + " überfällig"
        n == 0 -> "heute"
        n == 1 -> "morgen"
        n < 6 -> WEEKDAYS_LONG[LocalDate.ofEpochDay(epochDay).dayOfWeek.value - 1]
        else -> "${dayOfMonth(epochDay)}. ${monthShort(epochDay)}"
    }
}

fun pluralCards(n: Int) = if (n == 1) "1 Karte" else "$n Karten"

/** Montag der Woche, in der [epochDay] liegt. */
fun weekStart(epochDay: Long): Long = epochDay - (LocalDate.ofEpochDay(epochDay).dayOfWeek.value - DayOfWeek.MONDAY.value)

/** Initialen für Avatare: „Lena Meier“ → „LM“, „theo“ → „TH“. */
fun initials(name: String): String {
    val parts = name.trim().split(" ", "-", "_", ".").filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}

private val FALLBACK_BOARD_COLORS = listOf(0xFFD5DC7C, 0xFFC6B8EA, 0xFFF4B06A, 0xFF8FCCB8).map { Color(it) }

/**
 * Board-Farbe aus der Deck-API (Hex ohne „#“). Dunkle Töne werden aufgehellt, damit die dunkle Schrift auf
 * Boards, Kalenderblättern und Stapeln lesbar bleibt; ohne Farbe wählt der [index] eine Pastellfarbe aus dem Entwurf.
 */
fun boardColor(hex: String?, index: Int = 0): Color {
    val parsed = runCatching { Color(android.graphics.Color.parseColor("#" + hex!!.trimStart('#'))) }.getOrNull()
    val c = parsed ?: return FALLBACK_BOARD_COLORS[index.mod(FALLBACK_BOARD_COLORS.size)]
    return if (c.luminance() < 0.4f) lerp(c, Color.White, 0.5f) else c
}

@Composable
fun DeckIcon(@DrawableRes id: Int, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurface, size: Dp = 22.dp, description: String? = null) {
    Icon(painter = painterResource(id), contentDescription = description, tint = tint, modifier = modifier.size(size))
}

/** Runder Avatar mit Initialen: 26 dp (überlappend, mit Ring) oder 32 dp. */
@Composable
fun Avatar(
    text: String, modifier: Modifier = Modifier, small: Boolean = false,
    container: Color = DeckTheme.colors.accentSoft, content: Color = MaterialTheme.colorScheme.onSurface,
    ring: Color? = MaterialTheme.colorScheme.surface, size: Dp? = null,
) {
    val s = size ?: if (small) 26.dp else 32.dp
    Box(
        modifier.size(s).clip(CircleShape).background(container)
            .then(if (small && ring != null) Modifier.border(2.dp, ring, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        // Initialen wachsen nicht mit der Systemschrift, sonst sprengen sie den Kreis.
        val fixed = with(LocalDensity.current) { (if (s < 30.dp) 11.dp else 12.dp).toSp() }
        Text(text, color = content, fontSize = fixed, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Überlappende Avatare (`-3 dp` Versatz). */
@Composable
fun AvatarStack(names: List<String>, modifier: Modifier = Modifier, max: Int = 3, ring: Color = MaterialTheme.colorScheme.surface) {
    if (names.isEmpty()) return
    Row(modifier) {
        names.take(max).forEachIndexed { i, n ->
            Avatar(initials(n), small = true, ring = ring, modifier = Modifier.offset(x = (-3 * i).dp))
        }
    }
}

/** Runde Icon-Taste (44 dp Touch-Ziel). */
@Composable
fun IconBtn(@DrawableRes icon: Int, description: String, tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick).semantics { contentDescription = description; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) { DeckIcon(icon, tint = tint) }
}

/** Konto-Taste oben rechts: öffnet die Einstellungen. */
@Composable
fun MeButton(name: String, onClick: () -> Unit) {
    val c = DeckTheme.colors
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick).semantics { contentDescription = "Konto und Einstellungen"; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(lerp(c.head, c.headInk, 0.18f)), contentAlignment = Alignment.Center) {
            Text(initials(name), color = c.headInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Systemleisten-Symbole passend zur Farbe darunter (dunkle Symbole auf hellen Boardfarben). */
@Composable
fun SystemBarIcons(top: Color, bottom: Color) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val window = view.context.findActivity()?.window ?: return@SideEffect
        val ctl = WindowCompat.getInsetsController(window, view)
        ctl.isAppearanceLightStatusBars = top.luminance() > 0.4f
        ctl.isAppearanceLightNavigationBars = bottom.luminance() > 0.4f
    }
}

/** Einlauf: Karten werden ausgeteilt (nur die ersten, damit Scrollen ruhig bleibt). */
fun Modifier.dealIn(index: Int): Modifier = if (index > 9) this else composed {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 45L)
        a.animateTo(1f, tween(420, easing = CubicBezierEasing(0.2f, 0.85f, 0.25f, 1f)))
    }
    graphicsLayer {
        alpha = a.value
        translationY = (1f - a.value) * 46.dp.toPx()
        rotationZ = (1f - a.value) * 2.5f
    }
}

/**
 * Grundgerüst der Hauptseiten: farbige Kopfzeile mit großem Serifen-Titel, darunter die Inhaltsfläche
 * mit abgerundeten Ecken (oben 26, unten 22, wenn darunter die Leiste liegt).
 */
@Composable
fun HeaderScaffold(
    title: String,
    modifier: Modifier = Modifier,
    topColor: Color = DeckTheme.colors.head,
    topInk: Color = DeckTheme.colors.headInk,
    bottomRadius: Dp = 22.dp,
    navIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    header: @Composable ColumnScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    SystemBarIcons(topColor, if (bottomRadius > 0.dp) DeckTheme.colors.head else MaterialTheme.colorScheme.background)
    Column(modifier.fillMaxSize().background(topColor).statusBarsPadding()) {
        Row(
            Modifier.padding(start = if (navIcon != null) 10.dp else 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            navIcon?.invoke()
            FitText(title, MaterialTheme.typography.headlineLarge, topInk, Modifier.weight(1f))
            actions()
        }
        header()
        Box(
            Modifier.weight(1f).fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = bottomRadius, bottomEnd = bottomRadius))
                .background(MaterialTheme.colorScheme.background),
        ) { content() }
    }
}

/** Einzeilige Überschrift, die bei großer Schrift oder schmalem Display verkleinert statt abgeschnitten wird. */
@Composable
fun FitText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    var scale by remember(text) { mutableStateOf(1f) }
    Text(
        text, color = color, maxLines = 1, softWrap = false, modifier = modifier,
        style = style.copy(fontSize = style.fontSize * scale, lineHeight = style.lineHeight * scale),
        onTextLayout = { if (it.didOverflowWidth && scale > 0.5f) scale *= 0.92f },
    )
}

/** Kalenderblatt: Wochentag, großer Tag, Monat, in der Farbe des Boards; Überfälliges ist rot. */
@Composable
fun Leaf(dueEpochDay: Long, color: Color, late: Boolean, modifier: Modifier = Modifier, big: Boolean = false) {
    val c = DeckTheme.colors
    val bg = if (late) c.err else color
    val ink = if (late) MaterialTheme.colorScheme.background else OnPastel
    Column(
        modifier.widthIn(min = if (big) 76.dp else 58.dp).then(if (big) Modifier.heightIn(min = 88.dp) else Modifier).clip(RoundedCornerShape(11.dp)).background(bg).padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(weekdayShort(dueEpochDay), color = ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 14.sp)
        Text(dayOfMonth(dueEpochDay).toString(), color = ink, fontFamily = Fraunces, fontSize = if (big) 42.sp else 31.sp, fontWeight = FontWeight.SemiBold, lineHeight = if (big) 42.sp else 31.sp)
        Text(monthShort(dueEpochDay), color = ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 14.sp)
    }
}

/** Leere Stelle statt Kalenderblatt (großes Detail): gestrichelter Rahmen. */
@Composable
fun NoLeaf(modifier: Modifier = Modifier) {
    val c = DeckTheme.colors
    Box(
        modifier.widthIn(min = 76.dp).heightIn(min = 88.dp).dashedBorder(c.line, 2.dp, 11.dp),
        contentAlignment = Alignment.Center,
    ) { Text("Kein\nDatum", color = c.ink2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, lineHeight = 15.sp, modifier = Modifier.padding(horizontal = 6.dp)) }
}

fun Modifier.dashedBorder(color: Color, width: Dp, radius: Dp, alpha: Float = 1f): Modifier = drawBehind {
    drawRoundRect(
        color = color.copy(alpha = alpha), cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx()),
        style = Stroke(width = width.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
    )
}

/** Kartenfläche (Surface, 18 dp Radius, im Hellen mit feiner Linie darunter). */
@Composable
fun SurfaceCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val c = DeckTheme.colors
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surface)
            .then(if (light) Modifier.drawBehind { drawLine(c.line, androidx.compose.ui.geometry.Offset(18.dp.toPx(), size.height - 0.5f), androidx.compose.ui.geometry.Offset(size.width - 18.dp.toPx(), size.height - 0.5f), 1.dp.toPx()) } else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) { content() }
}

/** Leer- und Fehlerzustand: gestrichelte Geisterkarte, Serifen-Titel, kurzer Hinweis, optional Aktion. */
@Composable
fun StateBlock(@DrawableRes icon: Int, title: String, text: String? = null, action: Pair<String, () -> Unit>? = null) {
    val c = DeckTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.padding(top = 14.dp).size(width = 104.dp, height = 128.dp)) {
            Box(Modifier.fillMaxSize().rotate(-9f).dashedBorder(c.ink2, 2.dp, 15.dp, 0.5f))
            Box(
                Modifier.fillMaxSize().rotate(5f).clip(RoundedCornerShape(15.dp)).background(MaterialTheme.colorScheme.background)
                    .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center,
            ) { DeckIcon(icon, tint = MaterialTheme.colorScheme.primary, size = 40.dp) }
        }
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 26.dp, bottom = 8.dp))
        if (text != null) Text(text, color = c.ink2, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        if (action != null) PrimaryButton(action.first, action.second, Modifier.padding(top = 20.dp), fill = false)
    }
}

/** Ladezustand: pulsierende Platzhalter-Stapel. */
@Composable
fun Skeletons(count: Int = 3) {
    val c = DeckTheme.colors
    val t = rememberInfiniteTransition(label = "skeleton")
    val a by t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "alpha")
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        repeat(count) {
            Box(Modifier.padding(bottom = 24.dp).alpha(a).fillMaxWidth().height(124.dp)) {
                Box(Modifier.fillMaxSize().offset(y = 10.dp).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface))
                Box(Modifier.fillMaxSize().offset(y = 5.dp).clip(RoundedCornerShape(20.dp)).background(c.sunk))
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface))
            }
        }
    }
}

/** Haupt-Button: Akzentfläche, 56 dp hoch, 17 dp Radius. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, fill: Boolean = true) {
    Box(
        modifier.then(if (fill) Modifier.fillMaxWidth() else Modifier.widthIn(min = 200.dp)).heightIn(min = 56.dp)
            .alpha(if (enabled) 1f else 0.6f)
            .clip(RoundedCornerShape(17.dp)).background(MaterialTheme.colorScheme.primary)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = MaterialTheme.colorScheme.onPrimary, fontSize = 16.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
}

/** Zweitknopf mit Umriss (Abbrechen, Browser erneut öffnen). */
@Composable
fun OutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(17.dp))
            .border(1.5.dp, DeckTheme.colors.line, RoundedCornerShape(17.dp)).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}

/** Schalter wie im Entwurf: 52 × 32 dp, Daumen 24 dp. */
@Composable
fun DeckToggle(checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = DeckTheme.colors
    val x by animateDpAsState(if (checked) 24.dp else 4.dp, label = "thumb")
    Box(
        modifier.size(width = 52.dp, height = 32.dp).alpha(if (enabled) 1f else 0.5f).clip(CircleShape)
            .background(if (checked) MaterialTheme.colorScheme.primary else c.line)
            .clickable(enabled = enabled, role = Role.Switch) { onChange(!checked) }
            .semantics { stateDescription = if (checked) "An" else "Aus" },
    ) {
        Box(
            Modifier.offset(x = x, y = 4.dp).size(24.dp).clip(CircleShape)
                .background(if (checked) MaterialTheme.colorScheme.onPrimary else c.ink2),
        )
    }
}

/** Segmentwahl (Stapel, Darstellung): versenkte Fläche, gewählter Eintrag in [selectedColor]. */
@Composable
fun Pickr(
    options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier,
    selectedColor: Color = MaterialTheme.colorScheme.primary, selectedInk: Color = MaterialTheme.colorScheme.onPrimary,
) {
    val c = DeckTheme.colors
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(c.sunk).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(11.dp))
                    .background(if (on) selectedColor else Color.Transparent)
                    .clickable(role = Role.Button) { onSelect(i) }.padding(horizontal = 4.dp)
                    .semantics { stateDescription = if (on) "Gewählt" else "" },
                contentAlignment = Alignment.Center,
            ) {
                FitText(
                    label, TextStyle(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, fontFamily = MaterialTheme.typography.bodyLarge.fontFamily),
                    if (on) selectedInk else c.ink2, Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Gruppenüberschrift der Listen („Überfällig“, „Heute“): Serifen 21 sp, Zähler klein dahinter. */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier, count: Int? = null, color: Color = MaterialTheme.colorScheme.onBackground, first: Boolean = false) {
    Row(modifier.padding(start = 4.dp, end = 4.dp, top = if (first) 2.dp else 24.dp, bottom = 10.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text, color = color, style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Medium, fontSize = 21.sp, lineHeight = 23.sp, letterSpacing = (-0.02).sp))
        if (count != null) Text(count.toString(), color = DeckTheme.colors.ink2, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/** Kleines Quadrat in der Board-Farbe (vor dem Board-Namen). */
@Composable
fun BoardSquare(color: Color) {
    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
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
                containerColor = MaterialTheme.colorScheme.surface, color = MaterialTheme.colorScheme.onSurface,
            )
        },
        content = content,
    )
}

/** Umriss-Pille in der Kopfzeile („Nur meine“); gewählt: dunkle Fläche mit weißer Schrift. */
@Composable
fun FilterPill(text: String, selected: Boolean, ink: Color, onClick: () -> Unit, modifier: Modifier = Modifier, content: (@Composable RowScope.() -> Unit)? = null) {
    val shape = RoundedCornerShape(99.dp)
    Row(
        modifier.heightIn(min = 44.dp).clip(shape)
            .background(if (selected) OnPastel else Color.Transparent)
            .border(1.5.dp, if (selected) OnPastel else ink.copy(alpha = 0.45f), shape)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        content?.invoke(this)
        Text(text, color = if (selected) Color.White else ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}


/** Rot für „überfällig“ auf der Kopfzeile: hell auf dunkler, dunkel auf heller Kopfzeile. */
fun errOnHead(head: Color): Color = if (head.luminance() > 0.3f) Color(0xFF8F2C1C) else Color(0xFFEE8A77)

private val WEEKDAYS_LONG_PUBLIC = listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag")
fun weekdayLong(epochDay: Long) = WEEKDAYS_LONG_PUBLIC[LocalDate.ofEpochDay(epochDay).dayOfWeek.value - 1]
