package de.theo687.deck.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import de.theo687.deck.data.sync.SettingsState
import de.theo687.deck.ui.common.OutlineButton
import de.theo687.deck.ui.theme.DeckTheme

/** Die gemeinsame Einstellungsseite, ergänzt um das, was nur Android kann. */
@Composable
fun AndroidSettingsScreen(
    state: SettingsState,
    account: String,
    darkNow: Boolean,
    onBack: () -> Unit,
    onChange: ((SettingsState) -> SettingsState) -> Unit,
    onLogout: () -> Unit,
) {
    val context = LocalContext.current
    val canPost = rememberCanPostNotifications()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onChange { it.copy(notificationsEnabled = true) }
        // Abgelehnt: Android zeigt die Abfrage nach wiederholter Ablehnung nicht mehr, dann hilft nur die System-Einstellung.
        else openAppNotificationSettings(context)
    }
    val platform = SettingsPlatform(
        canPostNotifications = canPost,
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            else openAppNotificationSettings(context)
        },
        onColorsCopied = { Toast.makeText(context, "Farbwerte kopiert", Toast.LENGTH_SHORT).show() },
        updates = { UpdateSection() },
        battery = {
            HorizontalDivider(color = DeckTheme.colors.line, modifier = Modifier.padding(top = 14.dp))
            SettingRow("Akku", sub = "Samsung (One UI) verzögert Hintergrundjobs gern. Nimm die App von der Akku-Optimierung aus, damit Hinweise pünktlich kommen.") {}
            OutlineButton(
                "Akku-Einstellungen öffnen",
                { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                Modifier.padding(top = 10.dp),
            )
        },
    )
    SettingsScreen(platform, state, account, darkNow, onBack, onChange, onLogout)
}
