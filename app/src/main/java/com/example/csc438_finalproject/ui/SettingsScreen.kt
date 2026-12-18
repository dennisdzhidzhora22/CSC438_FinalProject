package com.example.csc438_finalproject.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.csc438_finalproject.data.ThemeMode
import com.example.csc438_finalproject.ui.theme.CSC438_FinalProjectTheme

// This is the Settings tab, with the user's profile, the theme options and deleting chat history
@Composable
fun SettingsScreen(
    myName: String,
    myUserId: String,
    themeMode: ThemeMode,
    onRename: (String) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // This will keep track of whether the "Delete all messages?" popup is open
    var showClearDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // This shows the user's avatar and lets them change their name
        SectionHeader("Profile")
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                InitialsAvatar(name = myName, userId = myUserId, size = 96.dp)
                Spacer(Modifier.height(16.dp))
                NameHeader(myName = myName, onRename = onRename)
                Text(
                    "This is the name all nearby and saved phones will see.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // This lets the user pick between the system's theme, light mode and dark mode
        SectionHeader("Appearance")
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(vertical = 8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    ThemeOption(
                        mode = mode,
                        selected = mode == themeMode,
                        onClick = { onThemeChange(mode) },
                    )
                }
            }
        }

        // This lets the user delete every saved message on this phone
        SectionHeader("Chat history")
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Messages are only saved on this phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = { showClearDialog = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete all messages") }
            }
        }
    }

    // This asks the user to confirm before deleting, since it can't be undone
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Delete all messages?") },
            text = { Text("This removes every conversation from this phone. This can't be undone, but the other people will still have their copies. Are you sure you want to delete chat history?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            },
        )
    }
}

// This is for each theme choice, tapping anywhere on the row picks it
@Composable
private fun ThemeOption(mode: ThemeMode, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(
            mode.label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 16.dp),
        )
    }
}

// This shows the user's name with an Edit button that swaps in a text box to change it
@Composable
fun NameHeader(myName: String, onRename: (String) -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var text by rememberSaveable { mutableStateOf("") }

    val save = {
        if (text.isNotBlank()) {
            onRename(text)
            editing = false
        }
    }

    if (editing) {
        // This is the text box for typing a new name, with Cancel and Save underneath
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = text,
                // The ViewModel also caps names at 20 characters, this just stops typing past it
                onValueChange = { if (it.length <= 20) text = it },
                label = { Text("Your name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = { editing = false }) { Text("Cancel") }
                TextButton(onClick = save, enabled = text.isNotBlank()) { Text("Save") }
            }
        }
    } else {
        // This shows the name in the middle with an Edit button next to it
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(myName, style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = {
                text = myName
                editing = true
            }) { Text("Edit") }
        }
    }
}

// This lets us see the screen in Android Studio without running the app
@Preview(showBackground = true)
@Composable
private fun SettingsPreview() {
    CSC438_FinalProjectTheme {
        SettingsScreen(
            myName = "Bukayo Saka",
            myUserId = "3f9a1c",
            themeMode = ThemeMode.System,
            onRename = {},
            onThemeChange = {},
            onClearHistory = {},
        )
    }
}