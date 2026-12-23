package de.theo687.deck.data

import de.theo687.deck.data.auth.CredentialStorage
import de.theo687.deck.data.auth.Credentials
import de.theo687.deck.data.local.DeckDao
import de.theo687.deck.data.remote.DeckApi
import de.theo687.deck.data.sync.NewEvent
import kotlinx.coroutines.CancellationException

/** Speicher je Konto. Platz 0 nutzt die bisherigen Dateien, damit ein bestehendes Konto angemeldet bleibt. */
interface AccountStorage {
    /** Gerätewerte; die Werte weiterer Konten liegen darin unter eigenem Präfix. */
    val meta: KeyValueStore
    fun credentials(slot: Int): CredentialStorage
    fun dao(slot: Int): DeckDao
}

/** Ein angemeldetes Konto. Jedes hat eigene Zugangsdaten, eine eigene Datenbank und eigene Merkwerte. */
data class Account(val slot: Int, val credentials: Credentials) {
    val name: String get() = credentials.loginName
    val host: String get() = credentials.server.substringAfter("://")
}

/** Ergebnis eines Abgleichs über alle Konten. */
class SyncOutcome(val events: List<NewEvent>, val error: Throwable?)

class Accounts(private val storage: AccountStorage) {
    private val meta get() = storage.meta

    private fun slots(): List<Int> = (meta.getString(KEY_SLOTS) ?: "0").split(",").mapNotNull { it.toIntOrNull() }

    fun all(): List<Account> = slots().mapNotNull { find(it) }

    fun find(slot: Int): Account? =
        if (slot in slots()) storage.credentials(slot).load()?.let { Account(slot, it) } else null

    fun active(): Account? {
        val all = all()
        val wanted = meta.getInt(KEY_ACTIVE, 0)
        return all.firstOrNull { it.slot == wanted } ?: all.firstOrNull()
    }

    fun activate(slot: Int) = meta.putInt(KEY_ACTIVE, slot)

    /** Legt ein Konto an und macht es aktiv; dasselbe Konto erneut angemeldet ersetzt nur das Passwort. */
    fun add(credentials: Credentials): Account {
        val existing = all()
        val slot = existing.firstOrNull {
            it.credentials.server == credentials.server && it.credentials.loginName == credentials.loginName
        }?.slot ?: maxOf(meta.getInt(KEY_NEXT, 0), (existing.maxOfOrNull { it.slot } ?: -1) + 1)
        storage.credentials(slot).save(credentials)
        // Plätze werden nie neu vergeben, damit nichts vom abgemeldeten Konto auftauchen kann.
        meta.putInt(KEY_NEXT, maxOf(meta.getInt(KEY_NEXT, 0), slot + 1))
        meta.putString(KEY_SLOTS, (existing.map { it.slot } + slot).distinct().joinToString(","))
        activate(slot)
        return Account(slot, credentials)
    }

    /** Meldet ein Konto ab und löscht seine Daten auf dem Gerät. */
    suspend fun remove(slot: Int) {
        val rest = all().map { it.slot } - slot
        meta.putString(KEY_SLOTS, rest.joinToString(","))
        storage.credentials(slot).clear()
        storage.dao(slot).clearEverything()
        DeckRepository.forget(meta(slot))
    }

    fun meta(slot: Int): KeyValueStore = if (slot == 0) meta else PrefixStore(meta, "a$slot.")

    fun dao(slot: Int): DeckDao = storage.dao(slot)

    fun look(slot: Int): BoardLook = BoardLook.load(meta(slot))

    fun repository(account: Account) = DeckRepository(
        DeckApi(account.credentials), storage.dao(account.slot), meta(account.slot), account.name,
    )

    /**
     * Gleicht alle Konten ab; ein Fehler bei einem hält die anderen nicht auf.
     * Bei mehreren Konten nennt jede Meldung das Konto.
     */
    suspend fun syncAll(): SyncOutcome {
        val accounts = all()
        val events = mutableListOf<NewEvent>()
        var error: Throwable? = null
        for (account in accounts) {
            try {
                val repository = repository(account)
                val fresh = repository.refresh() + runCatching { repository.syncNotifications() }.getOrDefault(emptyList())
                events += if (accounts.size > 1) fresh.map { it.copy(boardTitle = "${account.name}: ${it.boardTitle}") } else fresh
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e
            }
        }
        return SyncOutcome(events, error)
    }

    private companion object {
        const val KEY_SLOTS = "account_slots"
        const val KEY_ACTIVE = "account_active"
        const val KEY_NEXT = "account_next"
    }
}

/** Eigener Namensraum in einem gemeinsamen Speicher. */
private class PrefixStore(private val base: KeyValueStore, private val prefix: String) : KeyValueStore {
    override fun getBoolean(key: String, fallback: Boolean) = base.getBoolean(prefix + key, fallback)
    override fun getInt(key: String, fallback: Int) = base.getInt(prefix + key, fallback)
    override fun getLong(key: String, fallback: Long) = base.getLong(prefix + key, fallback)
    override fun getString(key: String) = base.getString(prefix + key)
    override fun putBoolean(key: String, value: Boolean) = base.putBoolean(prefix + key, value)
    override fun putInt(key: String, value: Int) = base.putInt(prefix + key, value)
    override fun putLong(key: String, value: Long) = base.putLong(prefix + key, value)
    override fun putString(key: String, value: String) = base.putString(prefix + key, value)
    override fun clear() = error("Ein Namensraum wird nicht als Ganzes geleert")
}
