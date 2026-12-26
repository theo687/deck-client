package de.theo687.deck.data

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WhatsNewTest {
    @Test fun appearsAfterAnUpdateUntilClosed() {
        val meta = MemoryStore()
        assertTrue(WhatsNew.isPending(meta, loggedIn = true))
        assertTrue(WhatsNew.isPending(meta, loggedIn = true)) // App vor dem Schließen beendet
        WhatsNew.markSeen(meta)
        assertFalse(WhatsNew.isPending(meta, loggedIn = true))
    }

    @Test fun freshInstallNeverShowsIt() {
        val meta = MemoryStore()
        assertFalse(WhatsNew.isPending(meta, loggedIn = false))
        assertFalse(WhatsNew.isPending(meta, loggedIn = true))
    }

    @Test fun iosOnlyItemsStayOffAndroid() {
        assertTrue(WhatsNew.items("Android").all { it.platform != "iOS" })
        assertTrue(WhatsNew.items("iOS").size > WhatsNew.items("Android").size)
    }
}
