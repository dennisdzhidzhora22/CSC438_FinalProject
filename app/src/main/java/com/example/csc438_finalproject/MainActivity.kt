package com.example.csc438_finalproject

import android.os.Bundle
import android.os.Build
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.example.csc438_finalproject.ui.theme.CSC438_FinalProjectTheme
import androidx.lifecycle.viewmodel.compose.viewModel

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

                // This is the phone we tapped connect on, waiting for the connection to finish
                var pendingEndpointId by remember { mutableStateOf<String?>(null) }

                // This will open the chat automatically once the connection is ready
                LaunchedEffect(state.peers, pendingEndpointId) {
                    val peer = pendingEndpointId?.let { state.peers[it] } ?: return@LaunchedEffect
                    if (peer.isConnected && peer.userId != null) {
                        openChatUserId = peer.userId
                        pendingEndpointId = null
                    }
                }

                // This is so that the phone's back button/gesture will only close the chat instead of the app
                BackHandler(enabled = openChatUserId != null) {
                    openChatUserId = null
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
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
                            val peer = state.peers.values
                                .filter { it.userId == chatUserId }
                                .maxByOrNull { it.isConnected }

                            ChatScreen(
                                peer = peer,
                                messages = state.messages[chatUserId].orEmpty(),
                                onSend = { text -> peer?.let { viewModel.sendMessage(it.endpointId, text) } },
                                onBack = { openChatUserId = null },
                                modifier = screenModifier,
                            )
                        }

                        else -> NearbyTestScreen(
                            state = state,
                            onConnect = { endpointId ->
                                pendingEndpointId = endpointId
                                viewModel.connect(endpointId)
                            },
                            onOpenChat = { userId -> openChatUserId = userId },
                            onRename = { name -> viewModel.setDisplayName(name) },
                            modifier = screenModifier,
                        )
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
                        peer.isConnected ->
                            Text("Connecting...")
                        else ->
                            Button(onClick = { onConnect(peer.endpointId) }) { Text("Connect") }
                    }
                }
            }
        }
    }
}