package com.example.csc438_finalproject.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.csc438_finalproject.PersonItem
import com.example.csc438_finalproject.ui.theme.CSC438_FinalProjectTheme

// This is the Contacts tab, with nearby people at the top, and saved people who aren't around below
@Composable
fun ContactsScreen(
    nearby: List<PersonItem>,
    savedAway: List<PersonItem>,
    onOpenChat: (String) -> Unit,
    onToggleSaved: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // This shows the people in range right now
        item { SectionHeader("Nearby") }
        if (nearby.isEmpty()) {
            item { EmptyText("Looking for people nearby...") }
        }
        items(nearby, key = { "nearby-" + it.userId }) { person ->
            ContactRow(person, onOpenChat, onToggleSaved)
        }

        // This will show saved people who aren't in range
        item { SectionHeader("Saved") }
        if (savedAway.isEmpty()) {
            item { EmptyText("Tap the star button on someone to keep their contact when they're not nearby.") }
        }
        items(savedAway, key = { "saved-" + it.userId }) { person ->
            ContactRow(person, onOpenChat, onToggleSaved)
        }
    }
}

// This is for each person in the contacts list, tapping on them will open the chat and automatically connect if they're nearby
@Composable
private fun ContactRow(
    person: PersonItem,
    onOpenChat: (String) -> Unit,
    onToggleSaved: (String, Boolean) -> Unit,
) {
    Surface(
        onClick = { onOpenChat(person.userId) },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InitialsAvatar(name = person.name, userId = person.userId)

            // This will show each person's name with their connection status underneath
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp),
            ) {
                Text(person.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    statusText(person),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // This is so that pressing the star button will either save or unsave this person
            IconButton(onClick = { onToggleSaved(person.userId, !person.isSaved) }) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = if (person.isSaved) "Remove from saved" else "Save contact",
                    tint = if (person.isSaved) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
}

// This is the status line under each name
private fun statusText(person: PersonItem): String = when {
    person.isConnected -> "Connected"
    person.isConnecting -> "Connecting..."
    person.isNearby -> "Nearby"
    else -> "Not nearby"
}

// This is for the section titles like "Nearby" and "Saved"
@Composable
fun SectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp),
    )
}

// This is for the message that is shown when a section has nobody in it
@Composable
private fun EmptyText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

// This lets us see the screen in Android Studio without running the app
@Preview(showBackground = true)
@Composable
private fun ContactsPreview() {
    CSC438_FinalProjectTheme {
        ContactsScreen(
            nearby = listOf(
                PersonItem(
                    "u1",
                    "Declan",
                    isNearby = true,
                    isConnected = true,
                    isSaved = true,
                    isConnecting = false
                ),
                PersonItem(
                    "u2",
                    "Alexis",
                    isNearby = true,
                    isConnected = false,
                    isSaved = false,
                    isConnecting = false
                ),
            ),
            savedAway = listOf(
                PersonItem(
                    "u3",
                    "William",
                    isNearby = false,
                    isConnected = false,
                    isSaved = true,
                    isConnecting = false
                ),
            ),
            onOpenChat = {},
            onToggleSaved = { _, _ -> },
        )
    }
}