package de.theo687.deck.data.auth

import de.theo687.deck.data.remote.createDeckHttpClient
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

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
    private val client: HttpClient = createDeckHttpClient(),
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

    suspend fun start(serverInput: String): LoginSession {
        val server = normalizeServer(serverInput)
        try {
            val resp = client.post("$server/index.php/login/v2") {
                header(HttpHeaders.UserAgent, USER_AGENT)
                setBody(FormDataContent(Parameters.Empty))
            }
            if (!resp.status.isSuccess()) throw LoginFailedException("Server antwortet mit ${resp.status.value}")
            val body = json.decodeFromString<StartResponse>(resp.bodyAsText())
            return LoginSession(body.login, body.poll.endpoint, body.poll.token)
        } catch (e: LoginFailedException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw LoginFailedException("Server nicht erreichbar oder keine Nextcloud: ${e.message}", e)
        }
    }

    /** Fragt den Endpunkt ab, bis der Nutzer im Browser zugestimmt hat (HTTP 404 = noch nicht). */
    suspend fun awaitCredentials(session: LoginSession): Credentials {
        val started = TimeSource.Monotonic.markNow()
        while (started.elapsedNow() < timeoutMs.milliseconds) {
            val result = try {
                val resp = client.post(session.pollEndpoint) {
                    header(HttpHeaders.UserAgent, USER_AGENT)
                    setBody(FormDataContent(Parameters.build { append("token", session.pollToken) }))
                }
                when {
                    resp.status == HttpStatusCode.NotFound -> null
                    resp.status.isSuccess() -> json.decodeFromString<PollResponse>(resp.bodyAsText())
                    else -> throw LoginFailedException("Anmeldung fehlgeschlagen (${resp.status.value})")
                }
            } catch (e: LoginFailedException) {
                throw e
            } catch (e: CancellationException) {
                throw e
            } catch (e: SerializationException) {
                throw e
            } catch (_: Exception) {
                null // kurzer Netzausfall: weiter versuchen
            }
            if (result != null) return Credentials(result.server.trimEnd('/'), result.loginName, result.appPassword)
            delay(pollIntervalMs)
        }
        throw LoginFailedException("Zeitüberschreitung: Anmeldung im Browser nicht abgeschlossen")
    }

    companion object { const val USER_AGENT = "Deck for Android" }
}
