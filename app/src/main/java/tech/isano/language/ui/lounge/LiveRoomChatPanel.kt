package tech.isano.language.ui.lounge

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import tech.isano.language.core.engine.rooms.LiveRoomMessage
import tech.isano.language.ui.theme.ElevatedNavy
import tech.isano.language.ui.theme.MutedSlateGrey
import tech.isano.language.ui.theme.PureWhite
import tech.isano.language.ui.theme.WarmCoral

@Composable
fun LiveRoomChatPanel(
    messages: List<LiveRoomMessage>,
    currentUserId: String?,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier,
    isSending: Boolean = false,
    errorMessage: String? = null
) {
    var draft by remember { mutableStateOf("") }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ElevatedNavy, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("ROOM CHAT", color = PureWhite, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        if (messages.isEmpty()) {
            Text("Ask a question, share a word, or clarify something in writing.", color = MutedSlateGrey)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    val mine = message.senderId == currentUserId
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (mine) WarmCoral.copy(alpha = 0.16f) else PureWhite.copy(alpha = 0.06f),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(10.dp)
                    ) {
                        Text(if (mine) "You" else message.senderName, color = WarmCoral, style = MaterialTheme.typography.labelMedium)
                        Text(message.body, color = PureWhite, style = MaterialTheme.typography.bodyMedium)
                        message.translatedBody?.let {
                            Text(it, color = MutedSlateGrey, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        if (!errorMessage.isNullOrBlank()) {
            Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(4000) },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Type a message…") },
                enabled = !isSending,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    val message = draft.trim()
                    if (message.isNotEmpty() && !isSending) {
                        onSend(message)
                        draft = ""
                    }
                })
            )
            IconButton(
                enabled = draft.isNotBlank() && !isSending,
                onClick = {
                    val message = draft.trim()
                    if (message.isNotEmpty()) {
                        onSend(message)
                        draft = ""
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message", tint = WarmCoral)
            }
        }
        Text("Messages are saved in the room so learners can catch up after reconnecting.", color = MutedSlateGrey, style = MaterialTheme.typography.labelSmall)
    }
}
