package de.theo687.deck.data.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request

/** Ergebnis von Schritt 1: Browser-URL für den Nutzer plus Polling-Daten. */
data class LoginSession(val loginUrl: String, val pollEndpoint: String, val pollToken: String)

/** Fertige Zugangsdaten (App-Passwort, kein Hauptpasswort). */
data class Credentials(val server: String, val loginName: String, val appPassword: String)

@Serializable private data class StartResponse(val poll: Poll, val login: String) {
    @Serializable data class Poll(val token: String, val endpoint: String)
}

@Serializable private data class PollResponse(val server: String, val loginName: String, val appPassword: String)

class LoginFailedException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Nextcloud Login Flow v2: https://docs.nextcloud.com/server/latest/developer_manual/client_apis/LoginFlow/index.html#login-flow-v2 */
class LoginFlowV2(
    private val client: OkHttpClient = OkHttpClient(),
    private val pollIntervalMs: Long = 2_000,
    private val timeoutMs: Long = 20 * 60_000,
) {
    private val json = Json { ignoreUnknownKeys = true }

    /** Normalisiert Eingaben wie „cloud.example.de/“ zu „https://cloud.example.de“. */
    fun normalizeServer(input: String): String {
        var s = input.trim().trimEnd('/')
        if (!s.startsWith("http://") && !s.startsWith("https://")) s = "https://$s"
        return s
    }

    suspend fun start(serverInput: String): LoginSession = withContext(Dispatchers.IO) {
        val server = normalizeServer(serverInput)
        val request = Request.Builder()
            .url("$server/index.php/login/v2")
            .header("User-Agent", USER_AGENT)
            .post(FormBody.Builder().build())
            .build()
        try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) throw LoginFailedException("Server antwortet mit ${resp.code}")
                val body = json.decodeFromString<StartResponse>(resp.body!!.string())
                LoginSession(body.login, body.poll.endpoint, body.poll.token)
            }
        } catch (e: LoginFailedException) {
            throw e
        } catch (e: Exception) {
            throw LoginFailedException("Server nicht erreichbar oder keine Nextcloud: ${e.message}", e)
        }
    }

    /** Fragt den Endpunkt ab, bis der Nutzer im Browser zugestimmt hat (HTTP 404 = noch nicht). */
    suspend fun awaitCredentials(session: LoginSession): Credentials = withContext(Dispatchers.IO) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val request = Request.Builder()
                .url(session.pollEndpoint)
                .header("User-Agent", USER_AGENT)
                .post(FormBody.Builder().add("token", session.pollToken).build())
                .build()
            val result = try {
                client.newCall(request).execute().use { resp ->
                    when {
                        resp.code == 404 -> null
                        resp.isSuccessful -> json.decodeFromString<PollResponse>(resp.body!!.string())
                        else -> throw LoginFailedException("Anmeldung fehlgeschlagen (${resp.code})")
                    }
                }
            } catch (e: LoginFailedException) {
                throw e
            } catch (_: java.io.IOException) {
                null // kurzer Netzausfall: weiter versuchen
            }
            if (result != null) return@withContext Credentials(result.server.trimEnd('/'), result.loginName, result.appPassword)
            delay(pollIntervalMs)
        }
        throw LoginFailedException("Zeitüberschreitung: Anmeldung im Browser nicht abgeschlossen")
    }

    companion object { const val USER_AGENT = "Deck for Android" }
}
