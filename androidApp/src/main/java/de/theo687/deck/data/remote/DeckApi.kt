package de.theo687.deck.data.remote

import de.theo687.deck.data.auth.Credentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Credentials as BasicAuth

@Serializable data class BoardDto(
    val id: Long,
    val title: String,
    val color: String? = null,
    val archived: Boolean = false,
    val deletedAt: Long = 0,
)

@Serializable data class UserDto(val uid: String, val displayname: String? = null)

@Serializable data class AssignmentDto(val participant: UserDto)

@Serializable data class LabelDto(val id: Long = 0, val title: String = "", val color: String? = null)

@Serializable data class AttachmentExtraDto(val filesize: Long = 0, val mimetype: String? = null)

/** Anhang einer Karte; [data] ist bei Dateianhängen der Dateiname. */
@Serializable data class AttachmentDto(
    val id: Long,
    val type: String = "",
    val data: String = "",
    val extendedData: AttachmentExtraDto? = null,
)

/** Board mit Labels und Mitgliedern (für die Auswahl im Kartendetail). */
@Serializable data class BoardDetailDto(
    val id: Long,
    val labels: List<LabelDto> = emptyList(),
    val users: List<UserDto> = emptyList(),
    val owner: UserDto? = null,
) {
    /** Besitzer und Mitglieder ohne Doppelte. */
    val members: List<UserDto> get() = (listOfNotNull(owner) + users).distinctBy { it.uid }
}

@Serializable data class CardDto(
    val id: Long,
    val title: String,
    val description: String? = null,
    val duedate: String? = null,
    val order: Int = 0,
    /** Fehlt bei älteren Deck-Versionen komplett; null-Wert heißt „nicht erledigt“. */
    val done: JsonElement? = null,
    val owner: JsonElement? = null,
    val labels: List<LabelDto> = emptyList(),
    val commentsCount: Int = 0,
    val assignedUsers: List<AssignmentDto> = emptyList(),
) {
    /** Neuere Deck-Versionen führen ein eigenes Erledigt-Feld, ältere nur die Spalte. */
    val supportsDoneField: Boolean get() = done != null
    val isDone: Boolean get() = (done as? JsonPrimitive)?.let { it !is JsonNull && it.content != "false" && it.content.isNotEmpty() } ?: false
    val ownerUid: String get() = when (val o = owner) {
        is JsonObject -> (o["uid"] as? JsonPrimitive)?.contentOrNull.orEmpty()
        is JsonPrimitive -> o.contentOrNull.orEmpty()
        else -> ""
    }
}

@Serializable data class StackDto(
    val id: Long,
    val title: String,
    val order: Int = 0,
    val cards: List<CardDto>? = null,
)

@Serializable data class CommentDto(
    val id: Long,
    val message: String,
    val actorDisplayName: String? = null,
    val actorId: String? = null,
    val creationDateTime: String? = null,
)

@Serializable private data class OcsComments(val ocs: Data) {
    @Serializable data class Data(val data: List<CommentDto> = emptyList())
}

/** Eintrag der Nextcloud-Notifications-API (nur [app] == "deck" ist für uns relevant). */
@Serializable data class NcNotification(
    @SerialName("notification_id") val id: Long,
    val app: String = "",
    val subject: String = "",
    val message: String = "",
)

@Serializable private data class OcsNotifications(val ocs: Data) {
    @Serializable data class Data(val data: List<NcNotification> = emptyList())
}

class DeckApiException(val code: Int, message: String) : Exception(message)

/** Dünner Client für die Deck-REST-API v1.1 (/index.php/apps/deck/api/v1.1) und die OCS-Kommentare. */
class DeckApi(
    private val credentials: Credentials,
    private val client: OkHttpClient = OkHttpClient(),
) {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private val base = "${credentials.server}/index.php/apps/deck/api/v1.1"
    private val ocs = "${credentials.server}/ocs/v2.php/apps/deck/api/v1.0"

    suspend fun boards(): List<BoardDto> = json.decodeFromString(call("GET", "$base/boards"))

    suspend fun board(boardId: Long): BoardDetailDto = json.decodeFromString(call("GET", "$base/boards/$boardId"))

    suspend fun setLabel(boardId: Long, stackId: Long, cardId: Long, labelId: Long, on: Boolean) {
        call("PUT", "$base/boards/$boardId/stacks/$stackId/cards/$cardId/${if (on) "assignLabel" else "removeLabel"}", buildJsonObject { put("labelId", labelId) })
    }

    suspend fun setAssignee(boardId: Long, stackId: Long, cardId: Long, uid: String, on: Boolean) {
        call("PUT", "$base/boards/$boardId/stacks/$stackId/cards/$cardId/${if (on) "assignUser" else "unassignUser"}", buildJsonObject { put("userId", uid) })
    }

    suspend fun attachments(boardId: Long, stackId: Long, cardId: Long): List<AttachmentDto> =
        json.decodeFromString(call("GET", "$base/boards/$boardId/stacks/$stackId/cards/$cardId/attachments"))

    /** Lädt einen Anhang nach [target] (mit Anmeldung, nicht im Speicher gepuffert). */
    suspend fun downloadAttachment(boardId: Long, stackId: Long, cardId: Long, attachmentId: Long, target: java.io.File) = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$base/boards/$boardId/stacks/$stackId/cards/$cardId/attachments/$attachmentId")
            .header("Authorization", BasicAuth.basic(credentials.loginName, credentials.appPassword))
            .header("OCS-APIRequest", "true")
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw DeckApiException(resp.code, "Deck-API antwortet mit ${resp.code}")
            resp.body!!.byteStream().use { input -> target.outputStream().use { input.copyTo(it) } }
        }
    }

    suspend fun stacks(boardId: Long): List<StackDto> = json.decodeFromString(call("GET", "$base/boards/$boardId/stacks"))

    suspend fun createStack(boardId: Long, title: String, order: Int): StackDto =
        json.decodeFromString(call("POST", "$base/boards/$boardId/stacks", buildJsonObject { put("title", title); put("order", order) }))

    suspend fun createCard(boardId: Long, stackId: Long, title: String): CardDto =
        json.decodeFromString(
            call("POST", "$base/boards/$boardId/stacks/$stackId/cards", buildJsonObject { put("title", title); put("type", "plain"); put("order", 999) }),
        )

    /** Verschiebt eine Karte: [fromStackId] steht im Pfad, das Ziel im Body. */
    suspend fun reorderCard(boardId: Long, fromStackId: Long, cardId: Long, toStackId: Long, order: Int) {
        call("PUT", "$base/boards/$boardId/stacks/$fromStackId/cards/$cardId/reorder", buildJsonObject { put("order", order); put("stackId", toStackId) })
    }

    /** [doneIso] wird nur gesendet, wenn [sendDone] gesetzt ist (Server kennt das Feld); null = nicht erledigt. */
    suspend fun updateCard(
        boardId: Long, stackId: Long, cardId: Long,
        title: String, description: String, owner: String, order: Int,
        dueIso: String?, sendDone: Boolean, doneIso: String?,
    ) {
        val body = buildJsonObject {
            put("title", title); put("description", description); put("type", "plain")
            put("owner", owner); put("order", order); put("duedate", dueIso)
            if (sendDone) put("done", doneIso)
        }
        call("PUT", "$base/boards/$boardId/stacks/$stackId/cards/$cardId", body)
    }

    suspend fun comments(cardId: Long): List<CommentDto> =
        runCatching { json.decodeFromString<OcsComments>(call("GET", "$ocs/cards/$cardId/comments")).ocs.data }.getOrDefault(emptyList())

    /** Server antwortet mit 204 und leerem Body, wenn nichts vorliegt. */
    suspend fun notifications(): List<NcNotification> {
        val body = call("GET", "${credentials.server}/ocs/v2.php/apps/notifications/api/v2/notifications")
        if (body.isBlank()) return emptyList()
        return json.decodeFromString<OcsNotifications>(body).ocs.data
    }

    suspend fun addComment(cardId: Long, message: String) {
        call("POST", "$ocs/cards/$cardId/comments", buildJsonObject { put("message", message) })
    }

    private suspend fun call(method: String, url: String, body: JsonObject? = null): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("Authorization", BasicAuth.basic(credentials.loginName, credentials.appPassword))
            .header("OCS-APIRequest", "true")
            .header("Accept", "application/json")
            .method(method, body?.toString()?.toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw DeckApiException(resp.code, "Deck-API antwortet mit ${resp.code}")
            resp.body?.string().orEmpty()
        }
    }
}
