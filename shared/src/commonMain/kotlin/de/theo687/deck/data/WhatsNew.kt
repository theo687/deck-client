package de.theo687.deck.data

/** Ein Punkt auf dem „Was ist neu“-Screen; [platform] schränkt ihn auf „Android“ oder „iOS“ ein. */
data class NewsItem(val title: String, val text: String, val platform: String? = null)

/**
 * Neuigkeiten der aktuellen Version. Sie erscheinen nach einem Update genau einmal.
 *
 * Vor einem Release: [ITEMS] ersetzen und [REVISION] um eins erhöhen, sonst bleibt der Screen aus.
 */
object WhatsNew {
    const val REVISION = 2

    private val ITEMS = listOf(
        NewsItem("Board öffnet sofort", "Nach dem Tippen auf ein Board bleibt die Übersicht nicht mehr kurz stehen.", platform = "iOS"),
        NewsItem("Updates über SideStore", "Jede neue Version bekommt eine eigene Nummer, damit SideStore sie als Update anbieten kann.", platform = "iOS"),
    )

    fun items(platform: String): List<NewsItem> = ITEMS.filter { it.platform == null || it.platform == platform }

    private const val KEY_SEEN = "whats_new_seen"

    /**
     * Ob der Screen beim Start erscheinen soll. Ohne Anmeldung ist es eine frische Installation:
     * dort gibt es kein „neu“, der Stand gilt gleich als gesehen.
     */
    fun isPending(meta: KeyValueStore, loggedIn: Boolean): Boolean {
        if (meta.getInt(KEY_SEEN, 0) >= REVISION) return false
        if (!loggedIn) markSeen(meta)
        return loggedIn
    }

    fun markSeen(meta: KeyValueStore) = meta.putInt(KEY_SEEN, REVISION)
}
