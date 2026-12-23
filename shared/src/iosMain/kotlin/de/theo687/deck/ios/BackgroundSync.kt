package de.theo687.deck.ios

import de.theo687.deck.DeckPlatform
import de.theo687.deck.data.Accounts
import de.theo687.deck.data.sync.NewEvent

/** Gleiche Schritte wie der Android-SyncWorker: senden, laden, Änderungen melden. Liefert false bei Fehlern. */
internal suspend fun backgroundSync(platform: DeckPlatform, accounts: Accounts, host: IosHost): Boolean {
    val outcome = accounts.syncAll()
    if (outcome.events.isNotEmpty() && platform.settings.load().notificationsEnabled) notify(host, outcome.events)
    return outcome.error == null
}

/** Eine gesammelte Benachrichtigung pro Abgleich (bei einer Änderung mit deren Text als Titel). */
private fun notify(host: IosHost, events: List<NewEvent>) {
    if (events.size == 1) host.showNotification(events.first().text, events.first().boardTitle)
    else host.showNotification("${events.size} Änderungen in Deck", events.take(6).joinToString("\n") { it.text })
}
