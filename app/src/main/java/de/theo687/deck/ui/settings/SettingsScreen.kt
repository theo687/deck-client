package de.theo687.deck.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import de.theo687.deck.data.sync.SettingsState
import de.theo687.deck.ui.theme.DeckTheme

@Composable
fun SettingsScreen(
    state: SettingsState,
    account: String,
    onChange: ((SettingsState) -> SettingsState) -> Unit,
    onLogout: () -> Unit,
) {
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onChange { it.copy(notificationsEnabled = granted) }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Einstellungen", style = MaterialTheme.typography.headlineLarge)
        Text("Angemeldet als $account", color = DeckTheme.colors.ink2)
        HorizontalDivider()

        Text("Darstellung", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Dark" to "Dunkel", "Light" to "Hell", "System" to "System").forEach { (mode, label) ->
                FilterChip(selected = state.themeMode == mode, onClick = { onChange { it.copy(themeMode = mode) } }, label = { Text(label) })
            }
        }
        HorizontalDivider()

        ToggleRow("Hintergrund-Abgleich", "Prüft regelmäßig auf Änderungen", state.syncEnabled) { on -> onChange { it.copy(syncEnabled = on) } }
        Text("Intervall", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(15, 30, 60).forEach { min ->
                FilterChip(
                    selected = state.intervalMinutes == min,
                    onClick = { onChange { it.copy(intervalMinutes = min) } },
                    label = { Text("$min Min") },
                    enabled = state.syncEnabled,
                )
            }
        }

        ToggleRow("Benachrichtigungen", "Zuweisungen, verschobene Karten, Fristen", state.notificationsEnabled) { on ->
            if (on && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            else onChange { it.copy(notificationsEnabled = on) }
        }

        HorizontalDivider()
        Text("Akku", style = MaterialTheme.typography.titleMedium)
        Text(
            "Samsung (One UI) verzögert Hintergrundjobs gern. Nimm die App von der Akku-Optimierung aus, damit Benachrichtigungen pünktlich kommen.",
            style = MaterialTheme.typography.bodyMedium,
            color = DeckTheme.colors.ink2,
        )
        OutlinedButton(
            onClick = { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Akku-Einstellungen öffnen") }

        HorizontalDivider()
        OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Abmelden") }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DeckTheme.colors.ink2)
        }
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}
