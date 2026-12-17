package com.example.csc438_finalproject

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.csc438_finalproject.ui.theme.CSC438_FinalProjectTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.csc438_finalproject.ui.ChatScreen
import com.example.csc438_finalproject.ui.ConversationsScreen

enum class Tab(val label: String, val icon: ImageVector) {
    Conversations("Chats", Icons.Default.Email),
    Contacts("Contacts", Icons.Default.Person),
    Settings("Settings", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CSC438_FinalProjectTheme {
                val viewModel: ChatViewModel = viewModel()
                val context = LocalContext.current

                var hasPermissions by remember {
                    mutableStateOf(NearbyPermissions.allGranted(context))
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    hasPermissions = NearbyPermissions.allGranted(context)
                }

                // This will ask for the necessary permissions as soon as the app opens
                LaunchedEffect(Unit) {
                    if (!hasPermissions) permissionLauncher.launch(NearbyPermissions.required)
                }

                // Once the permissions are granted, this will start the Nearby API
                LaunchedEffect(hasPermissions) {
                    if (hasPermissions) viewModel.start()
                }

                // This will read the latest state from the ViewModel so the screens update automatically
                val state by viewModel.uiState.collectAsState()

                // This stores the userId of the person we are currently speaking to. If null, it'll show the list of phones
                var openChatUserId by rememberSaveable { mutableStateOf<String?>(null) }

                var selectedTab by rememberSaveable { mutableStateOf(Tab.Conversations) }

                // This is so that the phone's back button/gesture will only close the chat instead of the app
                BackHandler(enabled = openChatUserId != null) {
                    openChatUserId = null
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        if (hasPermissions && openChatUserId == null) {
                            NavigationBar {
                                Tab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = selectedTab == tab,
                                        onClick = { selectedTab = tab },
                                        icon = { Icon(tab.icon, contentDescription = null) },
                                        label = { Text(tab.label) },
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    // This ensures that the status bar, nav bar and keyboard don't cover anything
                    val screenModifier = Modifier
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .imePadding()

                    val chatUserId = openChatUserId
                    when {
                        !hasPermissions -> PermissionsNeededScreen(
                            onRetry = { permissionLauncher.launch(NearbyPermissions.required) },
                            modifier = screenModifier,
                        )

                        chatUserId != null -> {
                            // This will prioritize the connected entry if there's more than one for this person
                            val peer = state.peerFor(chatUserId)

                            LaunchedEffect(chatUserId, peer?.endpointId) {
                                viewModel.connectTo(chatUserId)
                            }

                            ChatScreen(
                                peer = peer,
                                messages = state.messages[chatUserId].orEmpty(),
                                onSend = { text -> viewModel.sendMessage(chatUserId, text) },
                                onBack = { openChatUserId = null },
                                modifier = screenModifier,
                            )
                        }

                        else -> when (selectedTab) {
                            Tab.Conversations -> ConversationsScreen(
                                conversations = state.conversationList,
                                nearbyCount = state.nearbyPeople.size,
                                onOpenChat = { userId -> openChatUserId = userId },
                                onShowNearby = { selectedTab = Tab.Contacts },
                                modifier = screenModifier,
                            )
                            Tab.Contacts -> NearbyTestScreen( // placeholder until we have the actual Contacts screen
                                state = state,
                                onConnect = { chatUserId -> viewModel.connectTo(chatUserId) },
                                onOpenChat = { userId -> openChatUserId = userId },
                                onRename = { name -> viewModel.setDisplayName(name) },
                                modifier = screenModifier,
                            )
                            Tab.Settings -> Text("Settings coming soon", modifier = screenModifier)
                        }
                    }
                }
            }
        }
    }
}

// This screen shows up if the user denies the permissions, with a button to ask again
@Composable
fun PermissionsNeededScreen(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("This app needs Bluetooth, location services and nearby-device access in order to find other phones.")
        Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) {
            Text("Allow permissions")
        }
    }
}

// Shows the name other phones see, with an Edit button that swaps in a text field to change it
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

    Row(verticalAlignment = Alignment.CenterVertically) {
        if (editing) {
            OutlinedTextField(
                value = text,
                // The ViewModel also caps names at 20 characters, this just stops typing past it
                onValueChange = { if (it.length <= 20) text = it },
                label = { Text("Your name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = save, enabled = text.isNotBlank()) { Text("Save") }
            TextButton(onClick = { editing = false }) { Text("Cancel") }
        } else {
            Text(
                "You are appearing as: $myName",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = {
                text = myName
                editing = true
            }) { Text("Edit") }
        }
    }
}

// This is just a placeholder for the list of nearby phones until we make the Contacts screen from Figma
@Composable
fun NearbyTestScreen(
    state: ChatUiState,
    onConnect: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onRename: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            NameHeader(myName = state.myName, onRename = onRename)
        }
        if (state.peers.isEmpty()) {
            item { Text("Searching for any nearby phones...") }
        }
        items(state.nearbyPeers, key = { it.endpointId }) { peer ->
            val userId = peer.userId
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(peer.name, style = MaterialTheme.typography.titleSmall)
                    Text(peer.endpointId, style = MaterialTheme.typography.bodySmall)

                    // This will show a different button depending on how far along the connection is:
                    // Ready to chat = Open chat, still setting up = Connecting..., and not connected = Connect
                    when {
                        peer.isConnected && userId != null ->
                            Button(onClick = { onOpenChat(userId) }) { Text("Open chat") }
                        peer.isConnected || peer.isConnecting ->
                            Button(onClick = { }, enabled = false) { Text("Connecting...") }
                        else ->
                            Button(onClick = { userId?.let(onConnect) }, enabled = userId != null) { Text("Connect") }
                    }
                }
            }
        }
    }
}