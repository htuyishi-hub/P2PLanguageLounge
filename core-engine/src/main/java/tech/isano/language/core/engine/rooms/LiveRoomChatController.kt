package tech.isano.language.core.engine.rooms

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import tech.isano.language.core.engine.auth.SupabaseAuthRepository

class LiveRoomChatController(
    context: Context,
    private val liveKitRoomClient: LiveKitRoomClient,
    private val repository: LiveRoomChatRepository = LiveRoomChatRepository()
) {
    private val authRepository = SupabaseAuthRepository(context.applicationContext)
    private val _messages = MutableStateFlow<List<LiveRoomMessage>>(emptyList())
    val messages: StateFlow<List<LiveRoomMessage>> = _messages.asStateFlow()
    private val _currentUserId = MutableStateFlow<String?>(null)
    val currentUserId: StateFlow<String?> = _currentUserId.asStateFlow()
    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    private var roomId: String? = null
    private var currentUserName = "Learner"
    private var listener: Job? = null

    fun start(roomId: String, scope: CoroutineScope) {
        listener?.cancel()
        this.roomId = roomId
        listener = scope.launch {
            try {
                check(liveKitRoomClient.isConnected()) { "Connect to the live room before opening chat." }
                val session = authRepository.restoreSession()
                    ?: throw IllegalStateException("Please sign in again.")
                _currentUserId.value = session.userId
                currentUserName = repository.loadOwnDisplayName(session.userId, session.accessToken)
                _messages.value = repository.loadHistory(roomId, session.accessToken)
                liveKitRoomClient.chatEvents().collect { event ->
                    if (event.topic != LiveKitRoomClient.CHAT_TOPIC) return@collect
                    runCatching { JSONObject(String(event.data, Charsets.UTF_8)).toMessage() }
                        .getOrNull()?.let(::appendIfNew)
                }
            } catch (error: Exception) {
                _error.value = error.message ?: "Unable to open room chat."
            }
        }
    }

    suspend fun send(body: String) {
        val activeRoomId = roomId ?: throw IllegalStateException("Join a live room first.")
        if (_isSending.value) return
        _isSending.value = true
        _error.value = null
        try {
            val session = authRepository.restoreSession()
                ?: throw IllegalStateException("Please sign in again.")
            val saved = repository.send(
                roomId = activeRoomId,
                senderId = session.userId,
                senderName = currentUserName,
                body = body,
                accessToken = session.accessToken
            )
            appendIfNew(saved)
            val packet = JSONObject()
                .put("id", saved.id)
                .put("room_id", saved.roomId)
                .put("sender_id", saved.senderId)
                .put("sender_name", saved.senderName)
                .put("body", saved.body)
                .put("translated_body", saved.translatedBody)
                .put("created_at", saved.createdAt)
            liveKitRoomClient.publishChatPacket(packet.toString().toByteArray(Charsets.UTF_8))
        } catch (error: Exception) {
            _error.value = error.message ?: "Message could not be sent."
            throw error
        } finally {
            _isSending.value = false
        }
    }

    fun stop() {
        listener?.cancel()
        listener = null
        roomId = null
        _currentUserId.value = null
        _messages.value = emptyList()
    }

    private fun appendIfNew(message: LiveRoomMessage) {
        if (_messages.value.none { it.id == message.id }) {
            _messages.value = (_messages.value + message).sortedBy { it.createdAt }
        }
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
}
