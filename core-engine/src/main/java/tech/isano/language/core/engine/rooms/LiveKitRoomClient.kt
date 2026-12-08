package tech.isano.language.core.engine.rooms

import android.content.Context
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.room.Room
import io.livekit.android.room.track.DataPublishReliability
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.flow

/**
 * Owns one real LiveKit media room for the current authenticated session.
 * The caller must pass the access token from the encrypted Supabase session.
 */
class LiveKitRoomClient(context: Context) {
    private val appContext = context.applicationContext
    private val tokenRepository = LiveKitRoomTokenRepository()
    private var activeRoom: Room? = null

    suspend fun join(roomId: String, supabaseAccessToken: String, publishCamera: Boolean = true): Room {
        leave()
        val credentials = tokenRepository.requestCredentials(roomId, supabaseAccessToken)
        val room = LiveKit.create(appContext)
        try {
            room.connect(credentials.serverUrl, credentials.participantToken)
            room.localParticipant.setMicrophoneEnabled(true)
            if (publishCamera) room.localParticipant.setCameraEnabled(true)
            activeRoom = room
            return room
        } catch (error: Exception) {
            runCatching { room.disconnect() }
            throw error
        }
    }

    /** Reliable, room-wide text packet. Persist the message before publishing it. */
    suspend fun publishChatPacket(payload: ByteArray) {
        val room = checkNotNull(activeRoom) { "Join the live room before sending a message." }
        require(payload.isNotEmpty() && payload.size <= 15 * 1024) {
            "This chat message is too large to send."
        }
        room.localParticipant.publishData(
            payload,
            DataPublishReliability.RELIABLE,
            topic = CHAT_TOPIC
        ).getOrThrow()
    }

    /** Live messages from other participants in the currently connected room. */
    fun chatEvents(): Flow<RoomEvent.DataReceived> = flow {
        val room = activeRoom ?: return@flow
        room.events
            .onEach { event ->
                if (event is RoomEvent.DataReceived) emit(event)
            }
            .collect()
    }

    fun isConnected(): Boolean = activeRoom != null

    suspend fun leave() {
        val room = activeRoom ?: return
        activeRoom = null
        room.disconnect()
    }

    companion object {
        const val CHAT_TOPIC = "isano.chat.v1"
    }
}
