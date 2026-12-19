package de.theo687.deck.data

import de.theo687.deck.data.auth.LoginFlowV2
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Test

class LoginFlowV2Test {
    @Test fun normalizesServerInput() {
        val flow = LoginFlowV2()
        assertEquals("https://cloud.example.de", flow.normalizeServer(" cloud.example.de/ "))
        assertEquals("http://192.168.1.2:8080", flow.normalizeServer("http://192.168.1.2:8080/"))
    }

    @Test fun startThenPollUntilApproved() = runBlocking {
        MockWebServer().use { server ->
            val base = server.url("/").toString().trimEnd('/')
            server.enqueue(MockResponse().setBody("""{"poll":{"token":"t0k","endpoint":"$base/poll"},"login":"$base/login"}"""))
            server.enqueue(MockResponse().setResponseCode(404))
            server.enqueue(MockResponse().setBody("""{"server":"$base/","loginName":"theo","appPassword":"abc"}"""))

            val flow = LoginFlowV2(pollIntervalMs = 10)
            val session = flow.start(base)
            assertEquals("$base/login", session.loginUrl)
            val creds = flow.awaitCredentials(session)
            assertEquals("theo", creds.loginName)
            assertEquals("abc", creds.appPassword)
            assertEquals(base, creds.server)
            assertEquals("/index.php/login/v2", server.takeRequest().path)
        }
    }
}
