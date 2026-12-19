package de.theo687.deck.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import de.theo687.deck.LoginUi
import de.theo687.deck.ui.theme.DeckTheme

@Composable
fun LoginScreen(state: LoginUi, onStart: (String) -> Unit, onCancel: () -> Unit) {
    var server by rememberSaveable { mutableStateOf("") }
    val uri = LocalUriHandler.current

    // Browser genau einmal pro Anmeldeversuch öffnen.
    val waitingUrl = (state as? LoginUi.Waiting)?.loginUrl
    LaunchedEffect(waitingUrl) { waitingUrl?.let(uri::openUri) }

    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(28.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Deck", style = MaterialTheme.typography.displayLarge)
        Text(
            "Melde dich bei deiner Nextcloud an. Die App erhält ein eigenes App-Passwort, dein Hauptpasswort bleibt im Browser.",
            style = MaterialTheme.typography.bodyLarge,
            color = DeckTheme.colors.ink2,
            modifier = Modifier.padding(top = 12.dp, bottom = 28.dp),
        )
        when (state) {
            is LoginUi.Waiting -> {
                Text("Warte auf Bestätigung im Browser …", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(16.dp))
                OutlinedButton(onClick = { uri.openUri(state.loginUrl) }, modifier = Modifier.fillMaxWidth()) { Text("Browser erneut öffnen") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Abbrechen") }
            }
            else -> {
                OutlinedTextField(
                    value = server,
                    onValueChange = { server = it },
                    label = { Text("Server-Adresse") },
                    placeholder = { Text("cloud.example.de") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (state is LoginUi.Failed) {
                    Text(state.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { onStart(server) },
                    enabled = server.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("Anmelden") }
            }
        }
    }
}
