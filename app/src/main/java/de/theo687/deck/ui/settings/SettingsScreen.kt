package de.theo687.deck.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.data.sync.SettingsState
import de.theo687.deck.ui.common.Avatar
import de.theo687.deck.ui.common.HeaderScaffold
import de.theo687.deck.ui.common.initials
import de.theo687.deck.ui.theme.DeckTheme
import de.theo687.deck.ui.theme.baseTokens
import de.theo687.deck.ui.theme.applyOverrides
import de.theo687.deck.ui.theme.contrastRatio
import de.theo687.deck.ui.theme.editableTokens
import de.theo687.deck.ui.theme.parseHex
import de.theo687.deck.ui.theme.toHex
import androidx.compose.material3.Text as M3Text

@Composable
fun SettingsScreen(
    state: SettingsState,
    account: String,
    darkNow: Boolean,
    onChange: ((SettingsState) -> SettingsState) -> Unit,
    onLogout: () -> Unit,
) {
    val context = LocalContext.current
    val c = DeckTheme.colors
    val canPost = rememberCanPostNotifications()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onChange { it.copy(notificationsEnabled = true) }
        // Abgelehnt: Android zeigt die Abfrage nach wiederholter Ablehnung nicht mehr, dann hilft nur die System-Einstellung.
        else openAppNotificationSettings(context)
    }

    HeaderScaffold(title = "Einstellungen", actions = { Avatar(initials(account), container = c.headInk.copy(alpha = 0.14f), content = c.headInk) }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            SettingRow("Konto", first = true) { Text(account, color = c.ink2, fontWeight = FontWeight.Bold) }
            SettingRow("Hinweise bei Änderungen", sub = if (canPost) "Zuweisungen, verschobene Karten, Fristen" else "Android blockiert Benachrichtigungen – zum Erlauben antippen") {
                Switch(state.notificationsEnabled && canPost, { on ->
                    if (on && !canPost) {
                        if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else openAppNotificationSettings(context)
                    } else onChange { it.copy(notificationsEnabled = on) }
                })
            }
            SettingRow("Hintergrund-Abgleich", sub = "Prüft regelmäßig auf Änderungen") {
                Switch(state.syncEnabled, { on -> onChange { it.copy(syncEnabled = on) } })
            }
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 60).forEach { min ->
                    FilterChip(
                        selected = state.intervalMinutes == min,
                        onClick = { onChange { it.copy(intervalMinutes = min) } },
                        label = { Text("$min Min") },
                        enabled = state.syncEnabled,
                    )
                }
            }
            SettingRow("Darstellung") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Dark" to "Dunkel", "Light" to "Hell", "System" to "System").forEach { (mode, label) ->
                        FilterChip(selected = state.themeMode == mode, onClick = { onChange { it.copy(themeMode = mode) } }, label = { Text(label) })
                    }
                }
            }

            ColorEditor(state, darkNow, onChange)

            HorizontalDivider(color = c.line, modifier = Modifier.padding(top = 14.dp))
            UpdateSection()
            HorizontalDivider(color = c.line, modifier = Modifier.padding(top = 14.dp))
            SettingRow("Akku") {}
            Text(
                "Samsung (One UI) verzögert Hintergrundjobs gern. Nimm die App von der Akku-Optimierung aus, damit Benachrichtigungen pünktlich kommen.",
                color = c.ink2, fontSize = 14.sp,
            )
            OutlinedButton(
                onClick = { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 48.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text("Akku-Einstellungen öffnen") }
            OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 24.dp).heightIn(min = 48.dp), shape = RoundedCornerShape(16.dp)) { Text("Abmelden") }
        }
    }
}

/** Zeile wie im Entwurf: Trennlinie oben, Beschriftung links, Wert/Schalter rechts, mindestens 52 dp hoch. */
@Composable
private fun SettingRow(title: String, sub: String? = null, first: Boolean = false, trailing: @Composable () -> Unit) {
    if (!first) HorizontalDivider(color = DeckTheme.colors.line)
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp)
            if (sub != null) Text(sub, fontSize = 12.5.sp, color = DeckTheme.colors.ink2)
        }
        trailing()
    }
}

/**
 * Farben selbst einstellen (wie im Prototyp): Token wählen, Hex-Feld oder Regler für Farbton, Sättigung, Helligkeit,
 * Kontrastanzeige, Zurücksetzen. Gilt für den gerade aktiven Modus (Hell oder Dunkel).
 */
@Composable
private fun ColorEditor(state: SettingsState, dark: Boolean, onChange: ((SettingsState) -> SettingsState) -> Unit) {
    val c = DeckTheme.colors
    var key by rememberSaveable { mutableStateOf("accent") }
    val overrides = if (dark) state.colorsDark else state.colorsLight
    val tokens = applyOverrides(baseTokens(dark), overrides, dark)
    val current = when (key) {
        "head" -> tokens.head; "bg" -> tokens.bg; "surface" -> tokens.surface
        "ink" -> tokens.ink; "ink2" -> tokens.ink2; else -> tokens.accent
    }
    fun set(color: Color) = onChange { s ->
        val m = (if (dark) s.colorsDark else s.colorsLight) + (key to color.toHex())
        if (dark) s.copy(colorsDark = m) else s.copy(colorsLight = m)
    }

    HorizontalDivider(color = c.line)
    Text("Farben selbst einstellen", fontSize = 15.sp, modifier = Modifier.padding(top = 14.dp))
    Text("Gilt für den aktuellen Modus (${if (dark) "Dunkel" else "Hell"}). Änderungen siehst du sofort.", color = c.ink2, fontSize = 12.5.sp, modifier = Modifier.padding(bottom = 8.dp))

    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        editableTokens.forEach { (k, label) ->
            FilterChip(selected = key == k, onClick = { key = k }, label = { Text(label) })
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
    Text("Text auf Hintergrund: ${"%.1f".format(a)}:1" + if (a < 4.5f) " (zu schwach, Ziel 4,5)" else "", color = if (a < 4.5f) Color(0xFFD0473A) else c.ink2, fontSize = 12.5.sp, fontWeight = if (a < 4.5f) FontWeight.SemiBold else FontWeight.Normal)
    Text("Schrift auf Akzent: ${"%.1f".format(b)}:1" + if (b < 4.5f) " (zu schwach, Ziel 4,5)" else "", color = if (b < 4.5f) Color(0xFFD0473A) else c.ink2, fontSize = 12.5.sp, fontWeight = if (b < 4.5f) FontWeight.SemiBold else FontWeight.Normal)
    TextButton(onClick = { onChange { s -> if (dark) s.copy(colorsDark = emptyMap()) else s.copy(colorsLight = emptyMap()) } }) { Text("Zurücksetzen") }
}

@Composable
private fun HslSlider(label: String, value: Float, max: Float, onValue: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, modifier = Modifier.size(width = 84.dp, height = 36.dp).padding(top = 8.dp))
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
