package tech.isano.language.core.engine.rooms

import android.content.Context
import io.livekit.android.LiveKit
import io.livekit.android.room.Room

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

    suspend fun leave() {
        val room = activeRoom ?: return
        activeRoom = null
        room.disconnect()
    }
}
