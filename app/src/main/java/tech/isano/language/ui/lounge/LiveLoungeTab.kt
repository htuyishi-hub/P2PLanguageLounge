package tech.isano.language.ui.lounge

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.livekit.android.room.Room
import io.livekit.android.compose.state.rememberTracks
import io.livekit.android.compose.ui.VideoTrackView
import androidx.core.content.ContextCompat
import tech.isano.language.lounge.LoungeViewModel
import tech.isano.language.ui.theme.ElevatedNavy
import tech.isano.language.ui.theme.ObsidianNavy
import tech.isano.language.ui.theme.PureWhite
import tech.isano.language.ui.theme.WarmCoral

@Composable
fun LiveLoungeTab(
    viewModel: LoungeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val messages by viewModel.chat.messages.collectAsState()
    val currentUserId by viewModel.chat.currentUserId.collectAsState()
    val isSending by viewModel.chat.isSending.collectAsState()
    val chatError by viewModel.chat.error.collectAsState()
    var roomTitle by remember { mutableStateOf("") }
    var languageCode by remember { mutableStateOf("en") }
    var pendingRoomId by remember { mutableStateOf<String?>(null) }
    var permissionError by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val roomId = pendingRoomId
        pendingRoomId = null
        if (roomId != null) {
            if (permissions[Manifest.permission.RECORD_AUDIO] == true ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            ) {
                viewModel.joinRoom(roomId, permissions[Manifest.permission.CAMERA] == true)
                permissionError = null
            } else {
                permissionError = "Microphone permission is needed to join a live conversation."
            }
        }
    }

    LaunchedEffect(Unit) { viewModel.refreshRooms() }

    Column(
        modifier = modifier.fillMaxSize().background(ObsidianNavy).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (state.activeRoom == null) {
            Text("Live Lounge", color = PureWhite, style = MaterialTheme.typography.headlineMedium)
            Text(
                "Join a teacher-led class, a community conversation, or a small-group practice room.",
                color = PureWhite.copy(alpha = 0.72f),
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedTextField(
                value = roomTitle,
                onValueChange = { roomTitle = it.take(120) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Room name") },
                singleLine = true
            )
            OutlinedTextField(
                value = languageCode,
                onValueChange = { languageCode = it.take(12) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Language code (e.g. en, fr, rw)") },
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = roomTitle.trim().length >= 2 && !state.isCreating,
                    onClick = {
                        viewModel.createRoom(roomTitle, languageCode, "community")
                        roomTitle = ""
                    }
                ) { Text(if (state.isCreating) "Creating…" else "Create community room") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = roomTitle.trim().length >= 2 && !state.isCreating,
                    onClick = {
                        viewModel.createRoom(roomTitle, languageCode, "practice")
                        roomTitle = ""
                    }
                ) { Text("Create practice room") }
                Button(
                    enabled = roomTitle.trim().length >= 2 && !state.isCreating,
                    onClick = {
                        viewModel.createRoom(roomTitle, languageCode, "teacher_class")
                        roomTitle = ""
                    }
                ) { Text("Create teacher class") }
                Button(onClick = viewModel::refreshRooms, enabled = !state.isLoading) {
                    Text("Refresh")
                }
            }
            if (state.isLoading) CircularProgressIndicator(color = WarmCoral)
            Text("Open rooms", color = PureWhite, style = MaterialTheme.typography.titleLarge)
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.rooms, key = { it.id }) { room ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = ElevatedNavy)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(room.title, color = PureWhite, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${room.kind.replace('_', ' ')} • ${room.languageCode.uppercase()} • ${room.level}",
                                color = PureWhite.copy(alpha = 0.7f)
                            )
                            Button(
                                enabled = !state.isJoining,
                                onClick = {
                                    val micGranted = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    val cameraGranted = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!micGranted || !cameraGranted) {
                                        pendingRoomId = room.id
                                        permissionLauncher.launch(
                                            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
                                        )
                                    } else {
                                        viewModel.joinRoom(room.id, publishCamera = true)
                                    }
                                }
                            ) { Text(if (state.isJoining) "Joining…" else "Join live room") }
                        }
                    }
                }
            }
        } else {
            val room = requireNotNull(state.activeRoom)
            Text(room.title, color = PureWhite, style = MaterialTheme.typography.headlineSmall)
            Text(
                "Live • ${state.participants.size} participant(s)",
                color = WarmCoral,
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                state.participants.joinToString("  •  "),
                color = PureWhite.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodySmall
            )
            Button(onClick = viewModel::leaveLobby) { Text("Leave room") }
            viewModel.currentRoom()?.let { room -> LiveKitVideoGrid(room = room) }
            LiveRoomChatPanel(
                messages = messages,
                currentUserId = currentUserId,
                onSend = viewModel::sendChatMessage,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                isSending = isSending,
                errorMessage = chatError
            )
        }

        val visibleError = permissionError ?: state.error
        if (!visibleError.isNullOrBlank()) {
            Text(visibleError, color = MaterialTheme.colorScheme.error)
        }
        Spacer(modifier = Modifier.height(2.dp))
    }
}


@Composable
private fun LiveKitVideoGrid(room: Room) {
    val tracks by rememberTracks(passedRoom = room)
    if (tracks.isEmpty()) {
        Text(
            "Camera is on. Video tiles will appear when participants publish camera tracks.",
            color = PureWhite.copy(alpha = 0.7f),
            style = MaterialTheme.typography.bodySmall
        )
    } else {
        LazyRow(
            modifier = Modifier.fillMaxWidth().height(190.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(tracks.size) { index ->
                VideoTrackView(
                    trackReference = tracks[index],
                    room = room,
                    modifier = Modifier.width(240.dp).height(180.dp)
                )
            }
        }
    }
}
