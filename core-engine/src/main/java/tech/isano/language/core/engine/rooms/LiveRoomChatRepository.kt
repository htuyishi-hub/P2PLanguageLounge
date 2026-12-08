package tech.isano.language.core.engine.rooms

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import tech.isano.language.core.engine.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class LiveRoomMessage(
    val id: String,
    val roomId: String,
    val senderId: String,
    val senderName: String,
    val body: String,
    val translatedBody: String?,
    val createdAt: String
)

class LiveRoomChatRepository {
    private val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY

    suspend fun loadHistory(roomId: String, accessToken: String): List<LiveRoomMessage> =
        withContext(Dispatchers.IO) {
            requireCredentials(roomId, accessToken)
            val query = "room_id=eq.${enc(roomId)}&select=id,room_id,sender_id,sender_name,body,translated_body,created_at&order=created_at.asc&limit=100"
            val response = request("GET", "/rest/v1/live_room_messages?$query", accessToken)
            List(response.length()) { index -> response.getJSONObject(index).toMessage() }
        }

    suspend fun loadOwnDisplayName(userId: String, accessToken: String): String =
        withContext(Dispatchers.IO) {
            requireCredentials("profile", accessToken)
            val response = request(
                "GET",
                "/rest/v1/profiles?id=eq.${enc(userId)}&select=display_name&limit=1",
                accessToken
            )
            response.optJSONObject(0)?.optString("display_name")?.trim()
                ?.takeIf { it.isNotBlank() } ?: "Learner"
        }

    suspend fun send(
        roomId: String,
        senderId: String,
        senderName: String,
        body: String,
        accessToken: String
    ): LiveRoomMessage = withContext(Dispatchers.IO) {
        requireCredentials(roomId, accessToken)
        require(senderId.isNotBlank()) { "Please sign in again." }
        val cleanBody = body.trim()
        require(cleanBody.isNotEmpty() && cleanBody.length <= 4000) {
            "Messages must contain between 1 and 4,000 characters."
        }
        val payload = JSONObject()
            .put("room_id", roomId)
            .put("sender_id", senderId)
            .put("sender_name", senderName.trim().take(80).ifBlank { "Learner" })
            .put("body", cleanBody)
        val response = request("POST", "/rest/v1/live_room_messages", accessToken, payload, "return=representation")
        check(response.length() > 0) { "The message was not saved." }
        response.getJSONObject(0).toMessage()
    }

    private fun JSONObject.toMessage() = LiveRoomMessage(
        id = getString("id"),
        roomId = getString("room_id"),
        senderId = getString("sender_id"),
        senderName = optString("sender_name").ifBlank { "Learner" },
        body = getString("body"),
        translatedBody = optString("translated_body").takeIf { it.isNotBlank() && it != "null" },
        createdAt = getString("created_at")
    )

    private fun request(
        method: String,
        path: String,
        accessToken: String,
        body: JSONObject? = null,
        prefer: String? = null
    ): JSONArray {
        val connection = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("apikey", publishableKey)
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
            if (prefer != null) setRequestProperty("Prefer", prefer)
        }
        return try {
            if (body != null) connection.outputStream.use {
                it.write(body.toString().toByteArray(Charsets.UTF_8))
            }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val error = runCatching { JSONObject(responseText) }.getOrNull()
                throw IllegalStateException(
                    error?.optString("message").orEmpty().ifBlank {
                        error?.optString("details").orEmpty()
                    }.ifBlank { "Chat request failed (HTTP $status)." }
                )
            }
            if (responseText.isBlank()) JSONArray() else JSONArray(responseText)
        } finally {
            connection.disconnect()
        }
    }

    private fun requireCredentials(roomId: String, accessToken: String) {
        require(roomId.isNotBlank()) { "Join a live room before opening its chat." }
        require(accessToken.isNotBlank()) { "Please sign in again." }
        require(baseUrl.startsWith("https://") && publishableKey.isNotBlank()) {
            "Supabase is not configured."
        }
    }

    private fun enc(value: String) = URLEncoder.encode(value, Charsets.UTF_8.name())
}
