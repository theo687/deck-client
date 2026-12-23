package de.theo687.deck.ios

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import de.theo687.deck.MainViewModel
import de.theo687.deck.data.KeyValueStore
import de.theo687.deck.data.sync.SettingsState
import de.theo687.deck.ui.settings.NotificationExplainDialog
import de.theo687.deck.ui.settings.SettingRow
import de.theo687.deck.ui.settings.SettingsPlatform
import de.theo687.deck.ui.theme.DeckTheme

private const val KEY_ASKED = "notif_permission_asked"

@Composable
internal fun iosSettingsPlatform(host: IosHost, onChange: ((SettingsState) -> SettingsState) -> Unit): SettingsPlatform {
    var allowed by remember { mutableStateOf(true) }
    // Auch nach der Rückkehr aus den System-Einstellungen neu prüfen.
    LifecycleResumeEffect(Unit) {
        host.notificationPermission { allowed = it }
        onPauseOrDispose {}
    }
    return SettingsPlatform(
        canPostNotifications = allowed,
        onRequestNotifications = {
            host.requestNotificationPermission { granted ->
                allowed = granted
                if (granted) onChange { it.copy(notificationsEnabled = true) } else host.openNotificationSettings()
            }
        },
        onColorsCopied = {},
        updates = {},
        battery = {
            HorizontalDivider(color = DeckTheme.colors.line, modifier = Modifier.padding(top = 14.dp))
            SettingRow("Hintergrund", sub = "iOS entscheidet selbst, wann die App abgleichen darf. Hinweise können deshalb deutlich später kommen als eingestellt.") {}
        },
    )
}

/** Fragt nach der ersten Anmeldung einmalig nach Benachrichtigungen. */
@Composable
internal fun IosNotificationPrompt(host: IosHost, meta: KeyValueStore, viewModel: MainViewModel) {
    var show by remember { mutableStateOf(!meta.getBoolean(KEY_ASKED, false)) }
    if (!show) return
    fun done() {
        show = false
        meta.putBoolean(KEY_ASKED, true)
    }
    NotificationExplainDialog(
        onAllow = {
            done()
            host.requestNotificationPermission { granted -> viewModel.updateSettings { it.copy(notificationsEnabled = granted) } }
        },
        onLater = ::done,
    )
}
