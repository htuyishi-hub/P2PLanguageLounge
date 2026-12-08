package tech.isano.language.core.engine.rooms

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import tech.isano.language.core.engine.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class LearningRoom(
    val id: String,
    val title: String,
    val languageCode: String,
    val level: String,
    val kind: String,
    val createdBy: String,
    val createdAt: String
)

class RoomDirectoryRepository {
    private val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY

    suspend fun listOpenRooms(accessToken: String): List<LearningRoom> = withContext(Dispatchers.IO) {
        requireSession(accessToken)
        val query = "status=eq.open&select=id,title,language_code,level,room_kind,created_by,created_at&order=created_at.desc&limit=100"
        val response = request("GET", "/rest/v1/learning_rooms?$query", accessToken)
        List(response.length()) { index -> response.getJSONObject(index).toLearningRoom() }
    }

    suspend fun createRoom(
        title: String,
        languageCode: String,
        level: String,
        kind: String,
        creatorId: String,
        accessToken: String
    ): LearningRoom = withContext(Dispatchers.IO) {
        requireSession(accessToken)
        require(title.trim().length in 2..120) { "Room names must be between 2 and 120 characters." }
        require(languageCode.isNotBlank()) { "Choose a language for this room." }
        require(kind in setOf("community", "practice", "teacher_class")) { "Unsupported room type." }
        require(creatorId.isNotBlank()) { "Please sign in again." }
        val payload = JSONObject()
            .put("title", title.trim())
            .put("language_code", languageCode.trim())
            .put("level", level.trim().ifBlank { "beginner" })
            .put("room_kind", kind)
            .put("created_by", creatorId)
        val response = request(
            "POST",
            "/rest/v1/learning_rooms",
            accessToken,
            payload,
            "return=representation"
        )
        check(response.length() > 0) { "Supabase did not return the new room." }
        response.getJSONObject(0).toLearningRoom()
    }

    suspend fun enroll(roomId: String, userId: String, accessToken: String) = withContext(Dispatchers.IO) {
        requireSession(accessToken)
        require(roomId.isNotBlank() && userId.isNotBlank()) { "Room or account information is missing." }
        val payload = JSONObject()
            .put("room_id", roomId)
            .put("user_id", userId)
            .put("status", "active")
        request(
            "POST",
            "/rest/v1/room_enrollments?on_conflict=room_id,user_id",
            accessToken,
            payload,
            "resolution=merge-duplicates,return=minimal"
        )
    }

    suspend fun leave(roomId: String, userId: String, accessToken: String) = withContext(Dispatchers.IO) {
        requireSession(accessToken)
        request(
            "PATCH",
            "/rest/v1/room_enrollments?room_id=eq.${enc(roomId)}&user_id=eq.${enc(userId)}",
            accessToken,
            JSONObject().put("status", "left"),
            "return=minimal"
        )
    }

    private fun JSONObject.toLearningRoom() = LearningRoom(
        id = getString("id"),
        title = getString("title"),
        languageCode = optString("language_code").ifBlank { "und" },
        level = optString("level").ifBlank { "beginner" },
        kind = optString("room_kind").ifBlank { "community" },
        createdBy = getString("created_by"),
        createdAt = optString("created_at")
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
                    }.ifBlank { "Room request failed (HTTP $status)." }
                )
            }
            if (responseText.isBlank()) JSONArray() else JSONArray(responseText)
        } finally {
            connection.disconnect()
        }
    }

    private fun requireSession(accessToken: String) {
        require(accessToken.isNotBlank()) { "Please sign in again." }
        require(baseUrl.startsWith("https://") && publishableKey.isNotBlank()) {
            "Supabase is not configured."
        }
    }

    private fun enc(value: String) = URLEncoder.encode(value, Charsets.UTF_8.name())
}
