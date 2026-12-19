package de.theo687.deck.ui.common

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormat = DateTimeFormatter.ofPattern("d. MMM yyyy", Locale.GERMAN)

fun formatDay(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(dayFormat)

/** Kopfzeile mit „Zurück“ und Titel für Unterseiten. */
@Composable
fun BackHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp, top = 8.dp, end = 20.dp)) {
        TextButton(onClick = onBack) { Text("‹ Zurück") }
        Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, modifier = Modifier.padding(start = 4.dp))
    }
}
