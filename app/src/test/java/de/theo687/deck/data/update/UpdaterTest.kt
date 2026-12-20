package de.theo687.deck.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterTest {
    @Test fun comparesVersions() {
        assertTrue(Updater.isNewer("v0.2.0", "0.1.0"))
        assertTrue(Updater.isNewer("v0.10.0", "0.9.0"))
        assertFalse(Updater.isNewer("v0.1.0", "0.1.0"))
        assertFalse(Updater.isNewer("v0.1.0", "0.1.0-debug"))
        assertTrue(Updater.isNewer("v0.2.0", "0.2.0-beta.1"))
        assertFalse(Updater.isNewer("v0.2.0-beta.1", "0.2.0"))
        assertTrue(Updater.isNewer("v0.2.0-beta.2", "0.2.0-beta.1"))
        assertTrue(Updater.isNewer("v0.2.0-beta.10", "0.2.0-beta.9"))
        assertFalse(Updater.isNewer("kein-tag", "0.1.0"))
    }

    private val json = """[
      {"tag_name":"v0.3.0-beta.1","prerelease":true,"draft":false,"body":"b","assets":[{"name":"deck-v0.3.0-beta.1.apk","browser_download_url":"https://x/beta.apk"}]},
      {"tag_name":"v0.2.0","prerelease":false,"draft":false,"body":"Neu","assets":[{"name":"deck-v0.2.0.apk","browser_download_url":"https://x/2.apk"}]},
      {"tag_name":"v0.4.0","prerelease":false,"draft":true,"assets":[{"name":"a.apk","browser_download_url":"https://x/draft.apk"}]},
      {"tag_name":"v0.5.0","prerelease":false,"draft":false,"assets":[]}
    ]"""

    @Test fun picksNewestStableWithApk() {
        val u = Updater.parseBest(json, "0.1.0", includePrereleases = false)!!
        assertEquals("0.2.0", u.version)
        assertEquals("https://x/2.apk", u.apkUrl)
    }

    @Test fun includesBetaWhenAsked() {
        assertEquals("0.3.0-beta.1", Updater.parseBest(json, "0.1.0", true)!!.version)
    }

    @Test fun nullWhenCurrent() {
        assertNull(Updater.parseBest(json, "0.2.0", false))
    }
}
