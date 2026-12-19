package de.theo687.deck.data.remote

import de.theo687.deck.data.auth.Credentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Credentials as BasicAuth
import okhttp3.OkHttpClient
import okhttp3.Request

@Serializable data class BoardDto(
    val id: Long,
    val title: String,
    val color: String? = null,
    val archived: Boolean = false,
    val deletedAt: Long = 0,
)

@Serializable data class UserDto(val uid: String, val displayname: String? = null)

@Serializable data class AssignmentDto(val participant: UserDto)

@Serializable data class CardDto(
    val id: Long,
    val title: String,
    val duedate: String? = null,
    val order: Int = 0,
    val assignedUsers: List<AssignmentDto> = emptyList(),
)

@Serializable data class StackDto(
    val id: Long,
    val title: String,
    val order: Int = 0,
    val cards: List<CardDto>? = null,
)

class DeckApiException(val code: Int, message: String) : Exception(message)

/** Dünner Client für die Deck-REST-API v1.1 (/index.php/apps/deck/api/v1.1). */
class DeckApi(
    private val credentials: Credentials,
    private val client: OkHttpClient = OkHttpClient(),
) {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private val base = "${credentials.server}/index.php/apps/deck/api/v1.1"

    suspend fun boards(): List<BoardDto> = get("$base/boards")

    suspend fun stacks(boardId: Long): List<StackDto> = get("$base/boards/$boardId/stacks")

    private suspend inline fun <reified T> get(url: String): T = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("Authorization", BasicAuth.basic(credentials.loginName, credentials.appPassword))
            .header("OCS-APIRequest", "true")
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw DeckApiException(resp.code, "Deck-API antwortet mit ${resp.code}")
            json.decodeFromString<T>(resp.body!!.string())
        }
    }
}
