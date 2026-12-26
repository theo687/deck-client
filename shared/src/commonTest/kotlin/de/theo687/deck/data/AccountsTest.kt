package de.theo687.deck.data

import de.theo687.deck.data.auth.CredentialStorage
import de.theo687.deck.data.auth.Credentials
import de.theo687.deck.data.local.BoardEntity
import de.theo687.deck.data.local.DeckDao
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class MemoryStore : KeyValueStore {
    private val values = mutableMapOf<String, Any>()
    override fun getBoolean(key: String, fallback: Boolean) = values[key] as? Boolean ?: fallback
    override fun getInt(key: String, fallback: Int) = values[key] as? Int ?: fallback
    override fun getLong(key: String, fallback: Long) = values[key] as? Long ?: fallback
    override fun getString(key: String) = values[key] as? String
    override fun putBoolean(key: String, value: Boolean) { values[key] = value }
    override fun putInt(key: String, value: Int) { values[key] = value }
    override fun putLong(key: String, value: Long) { values[key] = value }
    override fun putString(key: String, value: String) { values[key] = value }
    override fun clear() = values.clear()
}

private class MemoryStorage : AccountStorage {
    override val meta = MemoryStore()
    val saved = mutableMapOf<Int, Credentials>()
    override fun credentials(slot: Int) = object : CredentialStorage {
        override fun load() = saved[slot]
        override fun save(credentials: Credentials) { saved[slot] = credentials }
        override fun clear() { saved.remove(slot) }
    }
    override fun dao(slot: Int): DeckDao = error("nicht gebraucht")
}

class AccountsTest {
    private val theo = Credentials("https://cloud.example.org", "theo", "a")
    private val work = Credentials("https://work.example.org", "theo", "b")

    @Test fun existingLoginBecomesFirstAccount() {
        val storage = MemoryStorage().apply { saved[0] = theo }
        val accounts = Accounts(storage)
        assertEquals(listOf(0), accounts.all().map { it.slot })
        assertEquals(theo, accounts.active()?.credentials)
    }

    @Test fun addingKeepsTheOthersAndSwitches() {
        val accounts = Accounts(MemoryStorage().apply { saved[0] = theo })
        assertEquals(1, accounts.add(work).slot)
        assertEquals(work, accounts.active()?.credentials)
        accounts.activate(0)
        assertEquals(theo, accounts.active()?.credentials)
    }

    @Test fun sameLoginOnlyReplacesPassword() {
        val accounts = Accounts(MemoryStorage())
        accounts.add(theo)
        accounts.add(theo.copy(appPassword = "neu"))
        assertEquals(listOf("neu"), accounts.all().map { it.credentials.appPassword })
    }

    @Test fun freshInstallHasNoAccount() = assertNull(Accounts(MemoryStorage()).active())

    @Test fun boardLookSortsRecolorsAndSurvivesStorage() {
        val boards = listOf(BoardEntity(1, "A", "111111"), BoardEntity(2, "B", "222222"), BoardEntity(3, "C", null))
        val look = BoardLook().moved(listOf(1, 2, 3), 3, -2).withColor(2, "abcdef")
        val store = MemoryStore()
        look.save(store)
        val result = BoardLook.load(store).apply(boards + BoardEntity(4, "Neu", null))
        assertEquals(listOf(3L, 1L, 2L, 4L), result.map { it.id })
        assertEquals("abcdef", result[2].color)
        assertEquals("222222", look.withColor(2, null).apply(boards).first { it.id == 2L }.color)
    }
}
