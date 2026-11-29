package tech.isano.language.realtime

import android.content.Context
import io.livekit.android.LiveKit
import io.livekit.android.room.Room

/**
 * Credentials must be minted by a trusted server (planned Supabase Edge Function).
 * LiveKit API secrets and signing keys must never be embedded in the Android app.
 */
data class LiveKitRoomCredentials(
    val serverUrl: String,
    val participantToken: String
)

fun interface LiveKitTokenProvider {
    suspend fun getRoomCredentials(roomName: String): LiveKitRoomCredentials
}

/** Owns one LiveKit room connection for the active language practice session. */
class LiveKitRoomManager(
    context: Context,
    private val tokenProvider: LiveKitTokenProvider
) {
    private val appContext = context.applicationContext
    private var activeRoom: Room? = null

    suspend fun connect(roomName: String): Room {
        require(roomName.isNotBlank()) { "Room name must not be blank." }
        check(activeRoom == null) { "A LiveKit room is already connected." }

        val credentials = tokenProvider.getRoomCredentials(roomName)
        require(credentials.serverUrl.startsWith("wss://") || credentials.serverUrl.startsWith("ws://")) {
            "LiveKit server URL must use WebSocket transport."
        }
        require(credentials.participantToken.isNotBlank()) { "LiveKit participant token is missing." }

        val room = LiveKit.create(appContext)
        room.connect(credentials.serverUrl, credentials.participantToken)
        room.localParticipant.setMicrophoneEnabled(true)
        activeRoom = room
        return room
    }

    suspend fun disconnect() {
        val room = activeRoom ?: return
        activeRoom = null
        room.disconnect()
    }
}
