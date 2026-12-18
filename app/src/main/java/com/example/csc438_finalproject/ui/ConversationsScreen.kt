package com.example.csc438_finalproject.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import com.example.csc438_finalproject.ChatMessage
import com.example.csc438_finalproject.ConversationItem
import com.example.csc438_finalproject.PersonItem
import com.example.csc438_finalproject.ui.theme.CSC438_FinalProjectTheme

@Composable
fun ConversationsScreen(
    conversations: List<ConversationItem>,
    nearbyCount: Int,
    onOpenChat: (String) -> Unit,
    onShowNearby: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier.fillMaxSize()) {
        item {
            ListItem(
                headlineContent = { Text(if (nearbyCount == 1) "1 person nearby" else "$nearbyCount people nearby") },
                trailingContent = { Text("›") },
                modifier = Modifier.clickable(onClick = onShowNearby),
            )
            HorizontalDivider()
        }
        if (conversations.isEmpty()) {
            item {
                Text(
                    "No conversations yet. Connect to someone nearby to start chatting.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        items(conversations, key = { it.person.userId }) { convo ->
            ConversationRow(convo, onClick = { onOpenChat(convo.person.userId) })
        }
    }
}

@Composable
private fun ConversationRow(convo: ConversationItem, onClick: () -> Unit) {
    val last = convo.lastMessage
    ListItem(
        headlineContent = { Text(convo.person.name) },
        supportingContent = {
            Text(
                (if (last.fromMe) "You: " else "") + last.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingContent = { AvatarWithNearbyDot(convo.person) },
        trailingContent = { Text(last.timeText, style = MaterialTheme.typography.labelSmall) },
        modifier = Modifier.clickable(onClick = onClick),
    )
}

// This shows the person's initials avatar, with a small green dot in the corner if they're nearby
@Composable
private fun AvatarWithNearbyDot(person: PersonItem) {
    Box {
        InitialsAvatar(name = person.name, userId = person.userId, size = 48.dp)
        if (person.isNearby) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(14.dp)
                    .background(Color(0xFF2E7D32), CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ConversationsPreview() {
    val alex = PersonItem("u1", "Alex", isNearby = true, isConnected = true, isSaved = true, isConnecting = false)
    val sam = PersonItem("u2", "Sam", isNearby = false, isConnected = false, isSaved = false, isConnecting = false)
    CSC438_FinalProjectTheme {
        ConversationsScreen(
            conversations = listOf(
                ConversationItem(alex, ChatMessage("See you at the library", fromMe = false)),
                ConversationItem(sam, ChatMessage("Sounds good, thanks for the notes!", fromMe = true)),
            ),
            nearbyCount = 2,
            onOpenChat = {},
            onShowNearby = {},
        )
    }
}