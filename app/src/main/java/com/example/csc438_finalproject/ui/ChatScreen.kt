package com.example.csc438_finalproject.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import com.example.csc438_finalproject.ChatMessage
import com.example.csc438_finalproject.Peer

// This is for the screen that appears during actual conversation with another user, also allowing the creation of nicknames
@Composable
fun ChatScreen(
    peer: Peer?,
    name: String,
    userId: String,
    messages: List<ChatMessage>,
    onSetNickname: (String?) -> Unit,
    onSend: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {

    // This saves whatever is typed in the text box
    var draft by rememberSaveable { mutableStateOf("") }

    // This will keep track of whether the rename popup is open
    var showRenameDialog by rememberSaveable { mutableStateOf(false) }

    val listState = rememberLazyListState()

    // This is so you can only send messages once the 2 phones are actually connected
    val canSend = peer?.isConnected == true && peer.userId != null

    val status = when {
        canSend -> "Connected"
        peer == null -> "Not nearby"
        peer.isConnecting -> "Connecting..."
        else -> "Nearby, not connected"
    }

    // This sends whatever is typed and clears the text box
    fun send() {
        if (!canSend || draft.isBlank()) return
        onSend(draft)
        draft = ""
    }

    // This will scroll to the most recently sent message
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(modifier.fillMaxSize()) {

        // This is for the header of the chat screen, with a back button, the person's avatar, name, connection status and a rename button
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) { Text("‹ Back") }
            InitialsAvatar(name = name, userId = userId, size = 40.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
            ) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(
                    status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = { showRenameDialog = true }) { Text("Rename") }
        }
        HorizontalDivider()

        // This is where the messages actually show up
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(messages) { message ->
                MessageBubble(message, senderName = name)
            }
        }

        // This is for the text box and send button at the bottom of the screen
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                // This means that pressing Enter on the keyboard will send the message
                modifier = Modifier
                    .weight(1f)
                    .onPreviewKeyEvent { event ->
                        if (event.key == Key.Enter) {
                            if (event.type == KeyEventType.KeyDown) send()
                            true
                        } else {
                            false
                        }
                    },
                placeholder = { Text("Message") },
                enabled = canSend,
                maxLines = 4,
            )

            // This will send the message and reset the text box
            Button(
                onClick = { send() },
                enabled = canSend && draft.isNotBlank(),
                modifier = Modifier.padding(start = 8.dp),
            ) { Text("Send") }
        }
    }

    // This will show the rename popup when the Rename button is tapped
    if (showRenameDialog) {
        NicknameDialog(
            currentName = name,
            onSave = { nickname ->
                onSetNickname(nickname)
                showRenameDialog = false
            },
            onDismiss = { showRenameDialog = false },
        )
    }
}

// This is the popup for giving someone a nickname that only shows on the phone that is setting the nickname
@Composable
private fun NicknameDialog(
    currentName: String,
    onSave: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set a nickname") },
        text = {
            Column {
                Text(
                    "Only you will see this nickname. Leave it empty to use the name that this user set.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 20) text = it },
                    placeholder = { Text(currentName) },
                    singleLine = true,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

// These are for the chat bubbles, our messages are on the right
@Composable
fun MessageBubble(message: ChatMessage, senderName: String) {

    // Sets the color to differentiate between the messages
    val bubbleColor =
        if (message.fromMe) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant
    val textColor =
        if (message.fromMe) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (message.fromMe) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Surface(
            color = bubbleColor,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(max = 280.dp),
        ) {
            // Shows the name of the sender on each message received, as well as a time stamp
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (!message.fromMe) {
                    Text(senderName, style = MaterialTheme.typography.labelMedium, color = textColor)
                }
                Text(message.text, color = textColor)
                Text(
                    message.timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.End),
                )
            }
        }
    }
}