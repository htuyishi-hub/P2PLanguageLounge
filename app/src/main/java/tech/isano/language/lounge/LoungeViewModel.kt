package tech.isano.language.lounge

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tech.isano.language.core.engine.auth.SupabaseAuthRepository
import tech.isano.language.core.engine.rooms.LiveKitRoomClient
import tech.isano.language.core.engine.rooms.LiveRoomChatController
import tech.isano.language.core.engine.rooms.RoomDirectoryRepository

class LoungeViewModel(application: Application) : AndroidViewModel(application) {
    private val auth = SupabaseAuthRepository(application)
    private val rooms = RoomDirectoryRepository()
    private val liveKit = LiveKitRoomClient(application)
    val chat = LiveRoomChatController(application, liveKit)

    private val _uiState = MutableStateFlow(LoungeUiState())
    val uiState: StateFlow<LoungeUiState> = _uiState.asStateFlow()
    private var participantJob: Job? = null

    init {
        refreshRooms()
    }

    fun refreshRooms() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val session = auth.restoreSession()
                    ?: throw IllegalStateException("Please sign in to discover live rooms.")
                val available = rooms.listOpenRooms(session.accessToken)
                _uiState.value = _uiState.value.copy(rooms = available, isLoading = false)
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = error.message ?: "Unable to load live rooms."
                )
            }
        }
    }

    fun createRoom(title: String, languageCode: String, kind: String) {
        if (_uiState.value.isCreating) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isCreating = true, error = null)
            try {
                val session = auth.restoreSession()
                    ?: throw IllegalStateException("Please sign in again.")
                rooms.createRoom(
                    title = title,
                    languageCode = languageCode,
                    level = "beginner",
                    kind = kind,
                    creatorId = session.userId,
                    accessToken = session.accessToken
                )
                _uiState.value = _uiState.value.copy(isCreating = false)
                refreshRooms()
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    isCreating = false,
                    error = error.message ?: "Unable to create the room."
                )
            }
        }
    }

    fun joinRoom(roomId: String, publishCamera: Boolean) {
        if (_uiState.value.isJoining) return
        val selected = _uiState.value.rooms.firstOrNull { it.id == roomId } ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isJoining = true, error = null)
            try {
                val session = auth.restoreSession()
                    ?: throw IllegalStateException("Please sign in again.")
                if (selected.createdBy != session.userId) {
                    rooms.enroll(selected.id, session.userId, session.accessToken)
                }
                liveKit.join(selected.id, session.accessToken, publishCamera)
                chat.start(selected.id, viewModelScope)
                participantJob?.cancel()
                participantJob = viewModelScope.launch {
                    liveKit.participantNames().collect { names ->
                        _uiState.value = _uiState.value.copy(participants = names)
                    }
                }
                _uiState.value = _uiState.value.copy(
                    activeRoom = selected,
                    isJoining = false,
                    participants = liveKit.currentParticipantNames()
                )
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    isJoining = false,
                    error = error.message ?: "Unable to join this live room."
                )
            }
        }
    }

    fun currentRoom() = liveKit.currentRoom()

    fun sendChatMessage(body: String) {
        viewModelScope.launch {
            runCatching { chat.send(body) }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        error = error.message ?: "Message could not be sent."
                    )
                }
        }
    }

    fun leaveLobby() {
        val active = _uiState.value.activeRoom
        participantJob?.cancel()
        participantJob = null
        chat.stop()
        viewModelScope.launch {
            try {
                liveKit.leave()
                val session = auth.restoreSession()
                if (active != null && session != null && active.createdBy != session.userId) {
                    rooms.leave(active.id, session.userId, session.accessToken)
                }
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = error.message ?: "Unable to leave the room cleanly."
                )
            } finally {
                _uiState.value = _uiState.value.copy(
                    activeRoom = null,
                    participants = emptyList(),
                    isJoining = false
                )
                refreshRooms()
            }
        }
    }
}
