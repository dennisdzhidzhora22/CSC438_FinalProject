package com.example.csc438_finalproject

import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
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
                    if (hasPermissions) viewModel.start(Build.MODEL)
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    if (hasPermissions) {
                        NearbyTestScreen(viewModel, Modifier.padding(innerPadding))
                    } else {
                        PermissionsNeededScreen(
                            onRetry = { permissionLauncher.launch(NearbyPermissions.required) },
                            modifier = Modifier.padding(innerPadding),
                        )
                    }
                }
            }
        }
    }
}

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

// This is just a placeholder for the screens we're gonna use from Figma
@Composable
fun NearbyTestScreen(viewModel: ChatViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text("You are appearing as: ${state.myName}", style = MaterialTheme.typography.titleMedium)
        }
        if (state.peers.isEmpty()) {
            item { Text("Searching for any nearby phones...") }
        }
        items(state.nearbyPeers, key = { it.endpointId }) { peer ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(peer.name, style = MaterialTheme.typography.titleSmall)
                    Text(peer.endpointId, style = MaterialTheme.typography.bodySmall)
                    if (peer.isConnected) {
                        Button(onClick = {
                            viewModel.sendMessage(peer.endpointId, "Hello from ${state.myName}!")
                        }) { Text("Send test message") }

                        state.messages[peer.endpointId].orEmpty().forEach { msg ->
                            val sender = if (msg.fromMe) "Me" else peer.name
                            Text("$sender: ${msg.text} (${msg.timeText})")
                        }
                    } else {
                        Button(onClick = { viewModel.connect(peer.endpointId) }) {
                            Text("Connect")
                        }
                    }
                }
            }
        }
    }
}