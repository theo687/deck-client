package de.theo687.deck.ui.settings

import de.theo687.deck.resources.ic_back
import de.theo687.deck.resources.Res
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import de.theo687.deck.data.Account
import de.theo687.deck.ui.common.Avatar
import de.theo687.deck.ui.common.initials
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.data.sync.SettingsState
import de.theo687.deck.ui.common.DeckToggle
import de.theo687.deck.ui.common.IconBtn
import de.theo687.deck.ui.common.OutlineButton
import de.theo687.deck.ui.common.Pickr
import de.theo687.deck.ui.common.SystemBarIcons
import de.theo687.deck.ui.common.oneDecimal
import de.theo687.deck.ui.theme.DeckTheme
import de.theo687.deck.ui.theme.PALETTE_GRAPHITE
import de.theo687.deck.ui.theme.PALETTE_OLIVE
import de.theo687.deck.ui.theme.baseTokens
import de.theo687.deck.ui.theme.applyOverrides
import de.theo687.deck.ui.theme.contrastRatio
import de.theo687.deck.ui.theme.editableTokens
import de.theo687.deck.ui.theme.parseHex
import de.theo687.deck.ui.theme.toHex
import androidx.compose.material3.Text as M3Text

/** Alles, was nur die Plattform kann: Benachrichtigungsrechte, Updates, Akku-Hinweise, Kopier-Bestätigung. */
class SettingsPlatform(
    val canPostNotifications: Boolean,
    /** Fragt die Berechtigung an (oder öffnet die System-Einstellung), wenn noch keine vorliegt. */
    val onRequestNotifications: () -> Unit,
    val onColorsCopied: () -> Unit = {},
    /** Abschnitt „Updates“; auf iOS leer, dort aktualisiert SideStore. */
    val updates: @Composable () -> Unit = {},
    /** Plattformspezifische Hinweise (z. B. Akku-Optimierung unter Android). */
    val battery: @Composable () -> Unit = {},
)

@Composable
fun SettingsScreen(
    platform: SettingsPlatform,
    state: SettingsState,
    account: Account?,
    accounts: List<Account>,
    onSwitchAccount: (Int) -> Unit,
    onAddAccount: () -> Unit,
    darkNow: Boolean,
    onBack: () -> Unit,
    onChange: ((SettingsState) -> SettingsState) -> Unit,
    onWhatsNew: () -> Unit,
    onLogout: () -> Unit,
) {
    val c = DeckTheme.colors
    val canPost = platform.canPostNotifications

    SystemBarIcons(c.head, MaterialTheme.colorScheme.background)
    Column(Modifier.fillMaxSize().background(c.head).statusBarsPadding()) {
        Row(Modifier.padding(start = 10.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Res.drawable.ic_back, "Zurück zu den Boards", c.headInk, onBack)
        }
        Text(
            "Einstellungen", color = c.headInk, maxLines = 1,
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 42.sp, lineHeight = 44.sp),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp),
        )
        Column(
            Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 36.dp),
        ) {
            Column(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 20.dp)) {
                Text("Darstellung", fontSize = 16.5.sp)
                val modes = listOf("System", "Light", "Dark")
                Pickr(listOf("Automatisch", "Hell", "Dunkel"), modes.indexOf(state.themeMode).coerceAtLeast(0), { onChange { s -> s.copy(themeMode = modes[it]) } }, Modifier.padding(top = 10.dp))
            }
            Column(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 20.dp)) {
                Text("Palette", fontSize = 16.5.sp)
                val palettes = listOf(PALETTE_GRAPHITE, PALETTE_OLIVE)
                Pickr(
                    listOf("Graphit + Papier", "Olive + Sand"), palettes.indexOf(state.palette).coerceAtLeast(0),
                    { i -> onChange { s -> s.copy(palette = palettes[i], colorsDark = emptyMap(), colorsLight = emptyMap()) } }, Modifier.padding(top = 10.dp),
                )
            }
            SettingRow("Hinweise bei Änderungen", sub = if (canPost) "Kommentare, Zuweisungen, Verschiebungen" else "Android blockiert Benachrichtigungen, zum Erlauben antippen", first = true) {
                DeckToggle(state.notificationsEnabled && canPost, { on ->
                    if (on && !canPost) platform.onRequestNotifications()
                    else onChange { it.copy(notificationsEnabled = on) }
                })
            }
            SettingRow("Hintergrund-Abgleich", sub = "Prüft regelmäßig auf Änderungen") {
                DeckToggle(state.syncEnabled, { on -> onChange { it.copy(syncEnabled = on) } })
            }
            val intervals = listOf(15, 30, 60)
            Pickr(
                intervals.map { "$it Min" }, intervals.indexOf(state.intervalMinutes).coerceAtLeast(0),
                { onChange { s -> s.copy(intervalMinutes = intervals[it]) } }, Modifier.padding(vertical = 10.dp).alpha(if (state.syncEnabled) 1f else 0.5f),
            )
            Text(if (accounts.size > 1) "Konten" else "Konto", fontSize = 16.5.sp, modifier = Modifier.padding(start = 4.dp, top = 14.dp))
            accounts.forEach { a ->
                val active = a.slot == account?.slot
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 68.dp).clickable(enabled = !active, role = Role.RadioButton) { onSwitchAccount(a.slot) }
                        .semantics { selected = active }.padding(horizontal = 4.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Avatar(initials(a.name), size = 36.dp)
                    Column(Modifier.weight(1f)) {
                        Text(a.name, fontSize = 16.5.sp)
                        Text(a.host, fontSize = 13.5.sp, color = c.ink2)
                    }
                    Text(if (active) "Aktiv" else "Wechseln", fontSize = 13.5.sp, color = if (active) c.ok else c.ink2, fontWeight = FontWeight.SemiBold)
                }
                HorizontalDivider(color = c.line)
            }
            OutlineButton("Konto hinzufügen", onAddAccount, Modifier.padding(top = 12.dp, bottom = 14.dp))
            HorizontalDivider(color = c.line)

            ColorEditor(state, darkNow, onChange, platform.onColorsCopied)

            HorizontalDivider(color = c.line, modifier = Modifier.padding(top = 14.dp))
            platform.updates()
            platform.battery()
            OutlineButton("Was ist neu", onWhatsNew, Modifier.padding(top = 12.dp))
            OutlineButton(if (accounts.size > 1) "Von ${account?.name.orEmpty()} abmelden" else "Abmelden", onLogout, Modifier.padding(top = 12.dp))
        }
    }
}

/** Zeile wie im Entwurf: mindestens 68 dp, Trennlinie unten, Beschriftung links, Wert oder Schalter rechts. */
@Composable
fun SettingRow(title: String, sub: String? = null, first: Boolean = false, trailing: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.5.sp)
            if (sub != null) Text(sub, fontSize = 13.5.sp, color = DeckTheme.colors.ink2, lineHeight = 18.sp)
        }
        trailing()
    }
    HorizontalDivider(color = DeckTheme.colors.line)
}

/**
 * Farben selbst einstellen (wie im Prototyp): Token wählen, Hex-Feld oder Regler für Farbton, Sättigung, Helligkeit,
 * Kontrastanzeige, Zurücksetzen. Gilt für den gerade aktiven Modus (Hell oder Dunkel).
 */
@Composable
private fun ColorEditor(state: SettingsState, dark: Boolean, onChange: ((SettingsState) -> SettingsState) -> Unit, onCopied: () -> Unit) {
    val c = DeckTheme.colors
    var key by rememberSaveable { mutableStateOf("accent") }
    val overrides = if (dark) state.colorsDark else state.colorsLight
    val tokens = applyOverrides(baseTokens(dark, state.palette), overrides, dark)
    val current = when (key) {
        "head" -> tokens.head; "bg" -> tokens.bg; "surface" -> tokens.surface
        "ink" -> tokens.ink; "ink2" -> tokens.ink2; else -> tokens.accent
    }
    fun set(color: Color) = onChange { s ->
        val m = (if (dark) s.colorsDark else s.colorsLight) + (key to color.toHex())
        if (dark) s.copy(colorsDark = m) else s.copy(colorsLight = m)
    }

    Text("Farben selbst einstellen", fontSize = 16.5.sp, modifier = Modifier.padding(top = 22.dp, start = 4.dp))
    Text("Gilt für den aktuellen Modus (${if (dark) "Dunkel" else "Hell"}). Änderungen siehst du sofort.", color = c.ink2, fontSize = 12.5.sp, modifier = Modifier.padding(bottom = 8.dp))

    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        editableTokens.forEach { (k, label) ->
            val on = key == k
            val swatch = when (k) {
                "head" -> tokens.head; "bg" -> tokens.bg; "surface" -> tokens.surface
                "ink" -> tokens.ink; "ink2" -> tokens.ink2; else -> tokens.accent
            }
            Row(
                Modifier.heightIn(min = 46.dp).clip(RoundedCornerShape(13.dp)).background(if (on) c.sunk else c.sunk.copy(alpha = 0.5f))
                    .border(if (on) 2.dp else 0.dp, if (on) MaterialTheme.colorScheme.onBackground else Color.Transparent, RoundedCornerShape(13.dp))
                    .clickable { key = k }.padding(6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(swatch).border(1.dp, Color.Gray.copy(alpha = 0.5f), RoundedCornerShape(9.dp)))
                Text(label, fontSize = 14.sp, modifier = Modifier.padding(end = 8.dp))
            }
        }
    }

    var hex by rememberSaveable(key, current.toHex()) { mutableStateOf(current.toHex()) }
    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(current).border(1.dp, c.line, RoundedCornerShape(12.dp)))
        OutlinedTextField(
            value = hex,
            onValueChange = { v -> hex = v.lowercase(); parseHex(v)?.let(::set) },
            label = { M3Text("Hex") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f),
        )
    }

    val hsl = rgbToHsl(current)
    HslSlider("Farbton", hsl[0], 360f) { set(hslToColor(it, hsl[1], hsl[2])) }
    HslSlider("Sättigung", hsl[1] * 100f, 100f) { set(hslToColor(hsl[0], it / 100f, hsl[2])) }
    HslSlider("Helligkeit", hsl[2] * 100f, 100f) { set(hslToColor(hsl[0], hsl[1], it / 100f)) }

    val a = contrastRatio(tokens.ink, tokens.bg)
    val b = contrastRatio(tokens.accentInk, tokens.accent)
    Text("Text auf Hintergrund: ${oneDecimal(a.toDouble())}:1" + if (a < 4.5f) " (zu schwach, Ziel 4,5)" else "", color = if (a < 4.5f) Color(0xFFD0473A) else c.ink2, fontSize = 12.5.sp, fontWeight = if (a < 4.5f) FontWeight.SemiBold else FontWeight.Normal)
    Text("Schrift auf Akzent: ${oneDecimal(b.toDouble())}:1" + if (b < 4.5f) " (zu schwach, Ziel 4,5)" else "", color = if (b < 4.5f) Color(0xFFD0473A) else c.ink2, fontSize = 12.5.sp, fontWeight = if (b < 4.5f) FontWeight.SemiBold else FontWeight.Normal)
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TextButton(onClick = {
            val line = { m: Map<String, String> -> editableTokens.joinToString("; ") { (k, _) -> "--$k: ${m[k] ?: "(Standard)"}" } }
            clipboard.setText(androidx.compose.ui.text.AnnotatedString("light: ${line(state.colorsLight)}\ndark: ${line(state.colorsDark)}"))
            onCopied()
        }) { Text("Werte kopieren") }
        TextButton(onClick = { onChange { s -> if (dark) s.copy(colorsDark = emptyMap()) else s.copy(colorsLight = emptyMap()) } }) { Text("Zurücksetzen") }
    }
}

@Composable
private fun HslSlider(label: String, value: Float, max: Float, onValue: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, modifier = Modifier.widthIn(min = 84.dp).padding(top = 8.dp, end = 8.dp))
        Slider(value = value.coerceIn(0f, max), onValueChange = onValue, valueRange = 0f..max, modifier = Modifier.weight(1f))
    }
}

private fun rgbToHsl(c: Color): FloatArray {
    val r = c.red; val g = c.green; val b = c.blue
    val mx = maxOf(r, g, b); val mn = minOf(r, g, b)
    val l = (mx + mn) / 2f
    val d = mx - mn
    if (d == 0f) return floatArrayOf(0f, 0f, l)
    val s = if (l > 0.5f) d / (2f - mx - mn) else d / (mx + mn)
    val h = when (mx) {
        r -> ((g - b) / d + (if (g < b) 6f else 0f))
        g -> ((b - r) / d + 2f)
        else -> ((r - g) / d + 4f)
    } * 60f
    return floatArrayOf(h, s, l)
}

private fun hslToColor(h: Float, s: Float, l: Float): Color {
    val c = (1f - kotlin.math.abs(2f * l - 1f)) * s
    val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f
    val (r, g, b) = when {
        h < 60f -> Triple(c, x, 0f); h < 120f -> Triple(x, c, 0f); h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c); h < 300f -> Triple(x, 0f, c); else -> Triple(c, 0f, x)
    }
    return Color((r + m).coerceIn(0f, 1f), (g + m).coerceIn(0f, 1f), (b + m).coerceIn(0f, 1f))
}
