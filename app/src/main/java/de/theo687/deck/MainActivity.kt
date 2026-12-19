package de.theo687.deck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.theo687.deck.ui.theme.DeckTheme
import de.theo687.deck.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DeckTheme(mode = ThemeMode.Dark) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    PlaceholderScreen()
                }
            }
        }
    }
}

/** Platzhalter für M0: zeigt Theme, Schriften und Akzent. Wird ab M1 durch Login/Boards ersetzt. */
@Composable
fun PlaceholderScreen() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        Text(stringResource(R.string.m0_title), style = MaterialTheme.typography.displayLarge)
        Text(
            stringResource(R.string.m0_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 32.dp),
        )
        Button(onClick = {}) { Text(stringResource(R.string.m0_button)) }
    }
}

@Preview(showBackground = true, name = "Dunkel")
@Composable
private fun PreviewDark() = DeckTheme(ThemeMode.Dark) { Surface { PlaceholderScreen() } }

@Preview(showBackground = true, name = "Hell")
@Composable
private fun PreviewLight() = DeckTheme(ThemeMode.Light) { Surface { PlaceholderScreen() } }
