package com.example.csc438_finalproject.network

import kotlinx.coroutines.flow.SharedFlow

interface PeerTransport {
    val events: SharedFlow<TransportEvent>
    fun start(localName: String)
    fun stop()
    fun connect(endpointId: String)
    fun disconnect(endpointId: String)
    fun send(endpointId: String, bytes: ByteArray)
    fun updateName(localName: String)
}

sealed interface TransportEvent {
    data class PeerFound(val endpointId: String, val name: String) : TransportEvent
    data class PeerLost(val endpointId: String) : TransportEvent
    data class Connected(val endpointId: String, val name: String) : TransportEvent
    data class Disconnected(val endpointId: String) : TransportEvent
    class Received(val endpointId: String, val bytes: ByteArray) : TransportEvent
    data class ConnectFailed(val endpointId: String) : TransportEvent
}