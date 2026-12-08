package tech.isano.language.core.engine.rooms

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import tech.isano.language.core.engine.BuildConfig
import java.net.HttpURLConnection
import java.net.URL

data class LiveKitRoomCredentials(
    val serverUrl: String,
    val participantToken: String,
    val roomId: String,
    val roomTitle: String
)

/**
 * Obtains short-lived LiveKit credentials from the authenticated Supabase Edge Function.
 * No LiveKit API secret or room name is ever stored in the Android application.
 */
class LiveKitRoomTokenRepository {
    suspend fun requestCredentials(roomId: String, accessToken: String): LiveKitRoomCredentials =
        withContext(Dispatchers.IO) {
            require(roomId.isNotBlank()) { "Choose an assigned learning room first." }
            require(accessToken.isNotBlank()) { "Please sign in again." }
            val endpoint = BuildConfig.SUPABASE_URL.trimEnd('/') + "/functions/v1/livekit-room-token"
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
            }
            try {
                connection.outputStream.use {
                    it.write(JSONObject().put("room_id", roomId).toString().toByteArray(Charsets.UTF_8))
                }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val json = if (text.isBlank()) JSONObject() else JSONObject(text)
                if (status !in 200..299) {
                    throw IllegalStateException(json.optString("error").ifBlank {
                        "Unable to join this room (HTTP $status)."
                    })
                }
                LiveKitRoomCredentials(
                    serverUrl = json.getString("server_url"),
                    participantToken = json.getString("participant_token"),
                    roomId = json.getString("room_id"),
                    roomTitle = json.optString("room_title")
                )
            } finally {
                connection.disconnect()
            }
        }
}
