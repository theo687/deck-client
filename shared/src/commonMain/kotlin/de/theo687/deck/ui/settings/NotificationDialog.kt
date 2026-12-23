package de.theo687.deck.ui.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/** Kurze Erklärung vor der System-Abfrage nach Benachrichtigungen. */
@Composable
fun NotificationExplainDialog(onAllow: () -> Unit, onLater: () -> Unit) {
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text("Benachrichtigungen erlauben?") },
        text = { Text("Damit Du erfährst, wenn Dir eine Karte zugewiesen wird oder sich etwas ändert, braucht die App Deine Erlaubnis für Benachrichtigungen.") },
        confirmButton = { TextButton(onClick = onAllow) { Text("Erlauben") } },
        dismissButton = { TextButton(onClick = onLater) { Text("Später") } },
    )
}
