package com.example.csc438_finalproject

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.csc438_finalproject.data.AppSettings
import com.example.csc438_finalproject.data.ThemeMode
import com.example.csc438_finalproject.ui.AppTopBar
import com.example.csc438_finalproject.ui.ChatScreen
import com.example.csc438_finalproject.ui.ContactsScreen
import com.example.csc438_finalproject.ui.ConversationsScreen
import com.example.csc438_finalproject.ui.SettingsScreen
import com.example.csc438_finalproject.ui.theme.CSC438_FinalProjectTheme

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
            val context = LocalContext.current

            // This will load the saved theme choice, and keeps it in state so changing it redraws the whole app
            val appSettings = remember { AppSettings(context) }
            var themeMode by remember { mutableStateOf(appSettings.themeMode) }

            // This will decide if the app should be dark, depending on the theme choice
            val darkTheme = when (themeMode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }

            // This makes sure the clock and battery icons at the top are readable when the theme changes
            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { darkTheme },
                )
            }

            CSC438_FinalProjectTheme(darkTheme = darkTheme) {
                val viewModel: ChatViewModel = viewModel()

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

                // This will hold the pop-up message bar at the bottom, and shows any error the ViewModel sends
                val snackbarHostState = remember { SnackbarHostState() }
                LaunchedEffect(Unit) {
                    viewModel.errors.collect { message -> snackbarHostState.showSnackbar(message) }
                }

                // This stores the userId of the person we are currently speaking to. If null, it'll show the list of phones
                var openChatUserId by rememberSaveable { mutableStateOf<String?>(null) }

                var selectedTab by rememberSaveable { mutableStateOf(Tab.Conversations) }

                // This is so that the phone's back button/gesture will only close the chat instead of the app
                BackHandler(enabled = openChatUserId != null) {
                    openChatUserId = null
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    // This is the logo bar at the top, only shown on the tabs since a chat has its own header
                    topBar = {
                        if (hasPermissions && openChatUserId == null) {
                            AppTopBar(
                                myName = state.myName,
                                myUserId = viewModel.myUserId,
                                onProfileClick = { selectedTab = Tab.Settings },
                            )
                        }
                    },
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
                                name = state.nameOf(chatUserId),
                                userId = chatUserId,
                                messages = state.messages[chatUserId].orEmpty(),
                                onSetNickname = { nickname -> viewModel.setNickname(chatUserId, nickname) },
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
                            Tab.Contacts -> ContactsScreen(
                                nearby = state.nearbyPeople,
                                savedAway = state.savedAway,
                                onOpenChat = { userId -> openChatUserId = userId },
                                onToggleSaved = { userId, saved -> viewModel.setSaved(userId, saved) },
                                modifier = screenModifier,
                            )
                            Tab.Settings -> SettingsScreen(
                                myName = state.myName,
                                myUserId = viewModel.myUserId,
                                themeMode = themeMode,
                                onRename = { name -> viewModel.setDisplayName(name) },
                                onThemeChange = { mode ->
                                    themeMode = mode
                                    appSettings.themeMode = mode
                                },
                                onClearHistory = { viewModel.clearHistory() },
                                modifier = screenModifier,
                            )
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