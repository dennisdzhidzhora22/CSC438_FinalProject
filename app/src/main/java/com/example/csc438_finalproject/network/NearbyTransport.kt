package com.example.csc438_finalproject.network

import android.content.Context
import android.util.Log
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class NearbyTransport(context: Context) : PeerTransport {
    private val client: ConnectionsClient = Nearby.getConnectionsClient(context.applicationContext)
    private val serviceId = context.packageName
    private val strategy = Strategy.P2P_CLUSTER
    private var localName = ""

    private val _events = MutableSharedFlow<TransportEvent>(extraBufferCapacity = 64)
    override val events: SharedFlow<TransportEvent> = _events.asSharedFlow()

    private val endpointNames = mutableMapOf<String, String>()

    private companion object {
        const val TAG = "Nearby"
    }

    private fun startAdvertising() {
        val advertisingOptions = AdvertisingOptions.Builder().setStrategy(strategy).build()
        client.startAdvertising(localName, serviceId, connectionCallback, advertisingOptions)
            .addOnSuccessListener { Log.d(TAG, "Advertising as $localName") }
            .addOnFailureListener { e -> Log.e(TAG, "Advertising failed", e) }
    }

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            val bytes = payload.asBytes() ?: return
            Log.d(TAG, "Received ${bytes.size} from $endpointId")
            _events.tryEmit(TransportEvent.Received(endpointId, bytes))
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {

        }
    }

    private val connectionCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            Log.d(TAG, "Connection initiated with ${info.endpointName} ($endpointId)")
            endpointNames[endpointId] = info.endpointName
            client.acceptConnection(endpointId, payloadCallback)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            when (result.status.statusCode) {
                ConnectionsStatusCodes.STATUS_OK -> {
                    Log.d(TAG, "Connected to $endpointId")
                    val endpointName = endpointNames[endpointId] ?: "Unknown"
                    _events.tryEmit(TransportEvent.Connected(endpointId, endpointName))
                }
                ConnectionsStatusCodes.STATUS_CONNECTION_REJECTED -> {
                    Log.d(TAG, "Connection rejected by $endpointId")
                    endpointNames.remove(endpointId)
                    _events.tryEmit(TransportEvent.ConnectFailed(endpointId))
                }
                else -> {
                    Log.w(TAG, "Connection to $endpointId failed: ${result.status}")
                    endpointNames.remove(endpointId)
                    _events.tryEmit(TransportEvent.ConnectFailed(endpointId))
                }
            }
        }

        override fun onDisconnected(endpointId: String) {
            Log.d(TAG, "Disconnected from $endpointId")
            endpointNames.remove(endpointId)
            _events.tryEmit(TransportEvent.Disconnected(endpointId))
        }
    }

    private val discoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            Log.d(TAG, "Found ${info.endpointName} ($endpointId)")
            _events.tryEmit(TransportEvent.PeerFound(endpointId, info.endpointName))
        }

        override fun onEndpointLost(endpointId: String) {
            Log.d(TAG, "Lost $endpointId")
            _events.tryEmit(TransportEvent.PeerLost(endpointId))
        }
    }

    override fun start(localName: String) {
        this.localName = localName

        val advertisingOptions = AdvertisingOptions.Builder().setStrategy(strategy).build()
        client.startAdvertising(localName, serviceId, connectionCallback, advertisingOptions)
            .addOnSuccessListener { Log.d(TAG, "Advertising as $localName") }
            .addOnFailureListener { e -> Log.e(TAG, "Advertising failed", e) }

        val discoveryOptions = DiscoveryOptions.Builder().setStrategy(strategy).build()
        client.startDiscovery(serviceId, discoveryCallback, discoveryOptions)
            .addOnSuccessListener { Log.d(TAG, "Discovery started") }
            .addOnFailureListener { e -> Log.e(TAG, "Discovery failed", e) }
    }

    override fun connect(endpointId: String) {
        client.requestConnection(localName, endpointId, connectionCallback)
            .addOnFailureListener { e ->
                Log.e(TAG, "Connection request failed", e)
                _events.tryEmit(TransportEvent.ConnectFailed(endpointId))
            }
    }

    override fun disconnect(endpointId: String) {
        client.disconnectFromEndpoint(endpointId)
        endpointNames.remove(endpointId)
        _events.tryEmit(TransportEvent.Disconnected(endpointId))
    }

    override fun send(endpointId: String, bytes: ByteArray) {
        client.sendPayload(endpointId, Payload.fromBytes(bytes))
            .addOnFailureListener { e -> Log.e(TAG, "Send failed", e) }
    }

    override fun stop() {
        client.stopAdvertising()
        client.stopDiscovery()
        client.stopAllEndpoints()
        endpointNames.clear()
    }

    override fun updateName(localName: String) {
        this.localName = localName
        client.stopAdvertising()
        startAdvertising()
    }
}