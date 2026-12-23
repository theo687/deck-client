package de.theo687.deck.data

import de.theo687.deck.data.auth.LoginFlowV2
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LoginFlowV2Test {
    private val base = "https://cloud.example.de"
    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    @Test fun normalizesServerInput() {
        val flow = LoginFlowV2()
        assertEquals("https://cloud.example.de", flow.normalizeServer(" cloud.example.de/ "))
        assertEquals("http://192.168.1.2:8080", flow.normalizeServer("http://192.168.1.2:8080/"))
    }

    @Test fun startThenPollUntilApproved() = runTest {
        var polls = 0
        val paths = mutableListOf<String>()
        val engine = MockEngine { request ->
            paths += request.url.encodedPath
            when (request.url.encodedPath) {
                "/index.php/login/v2" ->
                    respond("""{"poll":{"token":"t0k","endpoint":"$base/poll"},"login":"$base/login"}""", HttpStatusCode.OK, jsonHeaders)
                else -> if (polls++ == 0) {
                    respond("", HttpStatusCode.NotFound)
                } else {
                    respond("""{"server":"$base/","loginName":"theo","appPassword":"abc"}""", HttpStatusCode.OK, jsonHeaders)
                }
            }
        }
        val flow = LoginFlowV2(HttpClient(engine), pollIntervalMs = 10)
        val session = flow.start(base)
        assertEquals("$base/login", session.loginUrl)
        val creds = flow.awaitCredentials(session)
        assertEquals("theo", creds.loginName)
        assertEquals("abc", creds.appPassword)
        assertEquals(base, creds.server)
        assertEquals(listOf("/index.php/login/v2", "/poll", "/poll"), paths)
    }
}
