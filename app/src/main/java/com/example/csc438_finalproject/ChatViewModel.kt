package com.example.csc438_finalproject

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.csc438_finalproject.data.ChatStore
import com.example.csc438_finalproject.data.LocalIdentity
import com.example.csc438_finalproject.network.NearbyTransport
import com.example.csc438_finalproject.network.PeerTransport
import com.example.csc438_finalproject.network.TransportEvent
import com.example.csc438_finalproject.protocol.AdvertisedName
import com.example.csc438_finalproject.protocol.WireCodec
import com.example.csc438_finalproject.protocol.WireMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// Since we're using Nearby, Peer represents a nearby phone
data class Peer(
    val endpointId: String,
    val name: String,
    val userId: String? = null,
    val isConnected: Boolean = false,
    val inRange: Boolean = true,
    val isConnecting: Boolean = false,
)

// This for the chat bubble, I also added a timestamp to it for the messages
@Serializable
data class ChatMessage(
    val text: String,
    val fromMe: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
) {
    val timeText: String
        get() = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(timestamp))
}

// Someone we've connected with at least once. Kept in people.json, keyed by userId
@Serializable
data class Person(
    val userId: String,
    val name: String,
    val saved: Boolean = false,
    val nickname: String? = null,
) {
    val shownName: String get() = nickname ?: name
}

// What the screens need to know about someone, worked out from peers + people
data class PersonItem(
    val userId: String,
    val name: String,
    val isNearby: Boolean,
    val isConnected: Boolean,
    val isSaved: Boolean,
    val isConnecting: Boolean
)

data class ConversationItem(
    val person: PersonItem,
    val lastMessage: ChatMessage,
)

// UI stuff for the screens, as well as using nearbyPeers as a "Contacts" page and conversations to show message history
data class ChatUiState(
    val myName: String = "",
    val isRunning: Boolean = false,
    val peers: Map<String, Peer> = emptyMap(), // Connected or in-range peers
    val messages: Map<String, List<ChatMessage>> = emptyMap(), // Message history per conversation
    val people: Map<String, Person> = emptyMap(), // Everyone we've connected with
) {
    val nearbyPeers: List<Peer> get() = peers.values.sortedBy { it.name }

    fun peerFor(userId: String): Peer? =
        peers.values.filter { it.userId == userId }.maxByOrNull { it.isConnected }

    fun nameOf(userId: String): String =
        people[userId]?.shownName ?: peerFor(userId)?.name ?: "Unknown"

    fun personItem(userId: String): PersonItem {
        val peer = peerFor(userId)
        return PersonItem(
            userId = userId,
            name = nameOf(userId),
            isNearby = peer != null,
            isConnected = peer?.isConnected == true,
            isSaved = people[userId]?.saved == true,
            isConnecting = peer?.isConnecting == true
        )
    }

    // Conversations tab: everyone we have messages with
    val conversationList: List<ConversationItem>
        get() = messages.mapNotNull { (userId, history) ->
            val last = history.lastOrNull() ?: return@mapNotNull null
            ConversationItem(personItem(userId), last)
        }.sortedByDescending { it.lastMessage.timestamp }

    // Contacts tab, top section: everyone in range
    val nearbyPeople: List<PersonItem>
        get() = peers.values.mapNotNull { it.userId }.distinct()
            .map { personItem(it) }
            .sortedBy { it.name.lowercase() }

    // Contacts tab, bottom section: saved people who aren't around
    val savedAway: List<PersonItem>
        get() = people.values.filter { it.saved && peerFor(it.userId) == null }
            .map { personItem(it.userId) }
            .sortedBy { it.name.lowercase() }
}

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private val transport: PeerTransport = NearbyTransport(application)
    private val identity = LocalIdentity(application)
    private val store = ChatStore(application)
    private val _uiState = MutableStateFlow(ChatUiState(messages = store.loadMessages(), people = store.loadPeople()))
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    // This is our own permanent ID, used for the avatar color in Settings
    val myUserId: String get() = identity.userId


    // This will send one-time error messages to the screens, such as when a connection fails
    private val _errors = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val errors: SharedFlow<String> = _errors.asSharedFlow()

    // This is for listening to the network layer
    init {
        viewModelScope.launch {
            transport.events.collect { handleEvent(it) }
        }
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.map { it.messages }.distinctUntilChanged().drop(1).collect { store.saveMessages(it) }
        }
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.map { it.people }.distinctUntilChanged().drop(1).collect { store.savePeople(it) }
        }
    }

    // These are called once permissions are granted by the user
    // Puts the phone in discovery mode
    fun start() {
        if (_uiState.value.isRunning) return
        _uiState.update { it.copy(myName = identity.displayName, isRunning = true) }
        transport.start(AdvertisedName.encode(identity.userId, identity.displayName))
    }

    // Called when a user tries to connect with a nearby phone
    fun connectTo(userId: String) {
        val peer = _uiState.value.peerFor(userId) ?: return
        if (peer.isConnected || peer.isConnecting) return
        updatePeer(peer.endpointId) { it.copy(isConnecting = true) }
        transport.connect(peer.endpointId)
    }

    // This is called when a user sends a message
    fun sendMessage(userId: String, text: String) {
        val trimmed = text.trim()
        val peer = _uiState.value.peerFor(userId)
        if (trimmed.isEmpty() || peer == null || !peer.isConnected) return
        val endpointId = peer.endpointId

        val chat = WireMessage.Chat(UUID.randomUUID().toString(), trimmed, System.currentTimeMillis())
        transport.send(endpointId, WireCodec.encode(chat))
        addMessage(userId, ChatMessage(trimmed, fromMe = true))
    }

    fun setDisplayName(newName: String) {
        val name = newName.trim().take(20)
        if (name.isEmpty() || name == identity.displayName) return

        identity.displayName = name
        _uiState.update { it.copy(myName = name) }
        transport.updateName(AdvertisedName.encode(identity.userId, name))

        val hello = WireCodec.encode(WireMessage.Hello(identity.userId, name))
        _uiState.value.peers.values.filter { it.isConnected }.forEach { transport.send(it.endpointId, hello) }
    }

    fun setSaved(userId: String, saved: Boolean) = updatePerson(userId) { it.copy(saved = saved) }

    fun setNickname(userId: String, nickname: String?) = updatePerson(userId) {
        it.copy(nickname = nickname?.trim()?.take(20)?.ifEmpty { null })
    }

    // This deletes every saved message on this phone, used by the button in Settings
    fun clearHistory() {
        _uiState.update { it.copy(messages = emptyMap()) }
    }

    private fun updatePerson(userId: String, change: (Person) -> Person) {
        _uiState.update { state ->
            val person = state.people[userId]
                ?: Person(userId, state.peerFor(userId)?.name ?: return@update state)
            state.copy(people = state.people + (userId to change(person)))
        }
    }

    private fun updatePeer(endpointId: String, change: (Peer) -> Peer) {
        _uiState.update { state ->
            val peer = state.peers[endpointId] ?: return@update state
            state.copy(peers = state.peers + (endpointId to change(peer)))
        }
    }

    // This tells the app what to do when certain events happen
    private fun handleEvent(event: TransportEvent) {
        when (event) {
            // A nearby phone is found
            is TransportEvent.PeerFound -> _uiState.update { state ->
                val (userId, name) = AdvertisedName.decode(event.name)
                if (userId == identity.userId) return@update state

                val existing = state.peers[event.endpointId]
                val peer = existing?.copy(name = name, userId = userId ?: existing.userId, inRange = true)
                    ?: Peer(event.endpointId, name, userId = userId)
                val others = state.peers.filterValues {
                    userId == null || it.userId != userId || it.isConnected
                }
                val known = userId?.let { state.people[it] }
                val people = if (known == null) state.people else state.people + (known.userId to known.copy(name = name))
                state.copy(peers = others + (event.endpointId to peer), people = people)
            }

            // A nearby phone is lost
            is TransportEvent.PeerLost -> _uiState.update { state ->
                val peer = state.peers[event.endpointId] ?: return@update state
                // This will keep peers that discovery can't see but are still connected
                if (peer.isConnected) state.copy(peers = state.peers + (event.endpointId to peer.copy(inRange = false)))
                else state.copy(peers = state.peers - event.endpointId)
            }

            // When we connect to a nearby phone
            is TransportEvent.Connected -> {
                val (userId, name) = AdvertisedName.decode(event.name)
                if (userId == identity.userId) {
                    Log.w("ChatViewModel", "Connected to myself via ${event.endpointId}, disconnecting")
                    _errors.tryEmit("This phone tried to connect to itself, so it was disconnected.")
                    transport.disconnect(event.endpointId)
                    return
                }

                _uiState.update { state ->
                    // If this is the first time connecting to the phone, add it to the list with its name
                    val peer = state.peers[event.endpointId] ?: Peer(event.endpointId, name, userId = userId)
                    state.copy(peers = state.peers + (event.endpointId to peer.copy(isConnected = true, isConnecting = false)))
                }
                transport.send(event.endpointId, WireCodec.encode(WireMessage.Hello(identity.userId, identity.displayName)))
            }

            // When we disconnect from a phone
            is TransportEvent.Disconnected -> _uiState.update { state ->
                val peer = state.peers[event.endpointId] ?: return@update state
                if (!peer.inRange) state.copy(peers = state.peers - event.endpointId)
                else state.copy(peers = state.peers + (event.endpointId to peer.copy(isConnected = false, isConnecting = false)))
            }

            // When a message is received
            is TransportEvent.Received -> when (val msg = WireCodec.decode(event.bytes)) {
                is WireMessage.Hello -> handleHello(event.endpointId, msg)
                is WireMessage.Chat -> {
                    val userId = _uiState.value.peers[event.endpointId]?.userId ?: return
                    addMessage(userId, ChatMessage(msg.text, fromMe = false))
                }
                null -> Log.w("ChatViewModel", "Ignored unreadable message from ${event.endpointId}")
            }

            // When a connection attempt fails, this stops showing "Connecting..." and informs the user of the failure
            is TransportEvent.ConnectFailed -> {
                val name = _uiState.value.peers[event.endpointId]?.name ?: "that phone"
                updatePeer(event.endpointId) { it.copy(isConnecting = false) }
                _errors.tryEmit("Couldn't connect to $name. Make sure they're still nearby and try again.")
            }
        }
    }

    // This is for actually sending and receiving messages along with message history
    private fun addMessage(userId: String, message: ChatMessage) {
        _uiState.update { state ->
            val history = state.messages[userId].orEmpty() + message
            state.copy(messages = state.messages + (userId to history))
        }
    }

    private fun handleHello(endpointId: String, hello: WireMessage.Hello) {
        if (hello.userId == identity.userId) {
            Log.w("ChatViewModel", "Connected to myself via $endpointId, disconnecting")
            _errors.tryEmit("This phone tried to connect to itself, so it was disconnected.")
            transport.disconnect(endpointId)
            return
        }
        _uiState.update { state ->
            val current = state.peers[endpointId] ?: return@update state
            val others = state.peers.filterValues { it.userId != hello.userId }
            val person = state.people[hello.userId]?.copy(name = hello.name) ?: Person(hello.userId, hello.name)
            state.copy(
                peers = others + (endpointId to current.copy(name = hello.name, userId = hello.userId)),
                people = state.people + (hello.userId to person)
            )
        }
    }

    override fun onCleared() {
        transport.stop()
        super.onCleared()
    }

}