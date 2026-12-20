package de.theo687.deck.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import de.theo687.deck.data.sync.Notifier

/** Öffnet die System-Einstellungen für Benachrichtigungen dieser App (nötig, wenn Android die Abfrage nicht mehr zeigt). */
fun openAppNotificationSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

/** Liefert den aktuellen Berechtigungsstand und aktualisiert ihn, wenn die App wieder in den Vordergrund kommt. */
@Composable
fun rememberCanPostNotifications(): Boolean {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(Notifier.canPost(context)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) granted = Notifier.canPost(context) }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    return granted
}

/**
 * Fragt nach dem Login einmalig (Android 13+) mit einer kurzen Erklärung nach der Berechtigung für Benachrichtigungen.
 * Wird sie abgelehnt, bleibt der Schalter in den Einstellungen aus und führt zur System-Einstellung.
 */
@Composable
fun NotificationPermissionPrompt(alreadyAsked: Boolean, onAsked: () -> Unit, onResult: (Boolean) -> Unit) {
    if (Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    var show by remember { mutableStateOf(!alreadyAsked && !Notifier.canPost(context)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> onResult(granted) }
    if (!show) return
    AlertDialog(
        onDismissRequest = { show = false; onAsked() },
        title = { Text("Benachrichtigungen erlauben?") },
        text = { Text("Damit Du erfährst, wenn Dir eine Karte zugewiesen wird oder sich etwas ändert, braucht die App Deine Erlaubnis für Benachrichtigungen.") },
        confirmButton = {
            TextButton(onClick = { show = false; onAsked(); launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Erlauben") }
        },
        dismissButton = { TextButton(onClick = { show = false; onAsked() }) { Text("Später") } },
    )
}
