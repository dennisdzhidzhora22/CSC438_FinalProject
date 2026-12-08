package com.example.csc438_finalproject

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.csc438_finalproject.network.NearbyTransport
import com.example.csc438_finalproject.network.PeerTransport
import com.example.csc438_finalproject.network.TransportEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Since we're using Nearby, Peer represents a nearby phone
data class Peer(
    val endpointId: String,
    val name: String,
    val isConnected: Boolean = false,
)

// This for the chat bubble, I also added a timestamp to it for the messages
data class ChatMessage(
    val text: String,
    val fromMe: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
) {
    val timeText: String
        get() = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))
}

// UI stuff for the screens, as well as using nearbyPeers as a "Contacts" page and conversations to show message history
data class ChatUiState(
    val myName: String = "",
    val isRunning: Boolean = false,
    val peers: Map<String, Peer> = emptyMap(),
    val messages: Map<String, List<ChatMessage>> = emptyMap(),
) {
    val nearbyPeers: List<Peer> get() = peers.values.sortedBy { it.name }

    val conversations: List<Peer>
        get() = peers.values
            .filter { it.isConnected || messages[it.endpointId].orEmpty().isNotEmpty() }
            .sortedByDescending { messages[it.endpointId]?.lastOrNull()?.timestamp ?: 0L }
}

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private val transport: PeerTransport = NearbyTransport(application)
    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    // This is for listening to the network layer
    init {
        viewModelScope.launch {
            transport.events.collect { handleEvent(it) }
        }
    }

    // These are called once permissions are granted by the user
    // Puts the phone in discovery mode
    fun start(myName: String) {
        if (_uiState.value.isRunning) return
        _uiState.update { it.copy(myName = myName, isRunning = true) }
        transport.start(myName)
    }

    // Called when a user tries to connect with a nearby phone
    fun connect(endpointId: String) {
        transport.connect(endpointId)
    }

    // This is called when a user sends a message
    fun sendMessage(endpointId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        if (_uiState.value.peers[endpointId]?.isConnected != true) return

        transport.send(endpointId, trimmed.toByteArray(Charsets.UTF_8))
        addMessage(endpointId, ChatMessage(trimmed, fromMe = true))
    }

    // This tells the app what to do when certain events happen
    private fun handleEvent(event: TransportEvent) {
        when (event) {
            // A nearby phone is found
            is TransportEvent.PeerFound -> _uiState.update { state ->
                val wasConnected = state.peers[event.endpointId]?.isConnected ?: false
                val peer = Peer(event.endpointId, event.name, wasConnected)
                state.copy(peers = state.peers + (event.endpointId to peer))
            }

            // A nearby phone is lost
            is TransportEvent.PeerLost -> _uiState.update { state ->
                val peer = state.peers[event.endpointId]
                // This will keep the message history of people we have chatted with
                if (peer == null || peer.isConnected || state.messages.containsKey(event.endpointId)) state
                else state.copy(peers = state.peers - event.endpointId)
            }

            // When we connect to a nearby phone
            is TransportEvent.Connected -> _uiState.update { state ->
                // If this is the first time connecting to the phone, add it to the list with an unknown name
                val peer = state.peers[event.endpointId] ?: Peer(event.endpointId, "Unknown")
                state.copy(peers = state.peers + (event.endpointId to peer.copy(isConnected = true)))
            }

            // When we disconnect from a phone
            is TransportEvent.Disconnected -> _uiState.update { state ->
                val peer = state.peers[event.endpointId] ?: return@update state
                state.copy(peers = state.peers + (event.endpointId to peer.copy(isConnected = false)))
            }

            // When a message is received
            is TransportEvent.Received -> {
                val text = String(event.bytes, Charsets.UTF_8)
                addMessage(event.endpointId, ChatMessage(text, fromMe = false))
            }
        }
    }

    // This is for actually sending and receiving messages along with message history
    private fun addMessage(endpointId: String, message: ChatMessage) {
        _uiState.update { state ->
            val history = state.messages[endpointId].orEmpty() + message
            state.copy(messages = state.messages + (endpointId to history))
        }
    }

    override fun onCleared() {
        transport.stop()
        super.onCleared()
    }

}