package tech.isano.language.core.engine.rooms

import android.content.Context
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.room.Room
import io.livekit.android.room.track.DataPublishReliability
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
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

    fun chatEvents(): Flow<RoomEvent.DataReceived> = flow {
        val room = activeRoom ?: return@flow
        room.events.collect { event ->
            if (event is RoomEvent.DataReceived) emit(event)
        }
    }

    fun currentParticipantNames(): List<String> {
        val room = activeRoom ?: return emptyList()
        return buildList {
            add(room.localParticipant.name?.takeIf { it.isNotBlank() } ?: "You")
            room.remoteParticipants.values.forEach { participant ->
                add(participant.name?.takeIf { it.isNotBlank() } ?: participant.identity.toString())
            }
        }
    }

    fun participantNames(): Flow<List<String>> = flow {
        val room = activeRoom ?: return@flow
        emit(currentParticipantNames())
        room.events.collect { event ->
            if (event is RoomEvent.ParticipantConnected ||
                event is RoomEvent.ParticipantDisconnected ||
                event is RoomEvent.ParticipantNameChanged
            ) {
                emit(currentParticipantNames())
            }
        }
    }

    fun currentRoom(): Room? = activeRoom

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
