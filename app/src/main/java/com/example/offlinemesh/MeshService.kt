package com.example.offlinemesh

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.example.offlinemesh.models.SosMessage
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.*
import com.google.android.gms.nearby.connection.Strategy
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

class MeshService : Service() {
    companion object {
        var instance: MeshService? = null
        private const val TAG = "MeshService"
    }

    private val executor = Executors.newSingleThreadExecutor()
    private val connectionsClient by lazy { Nearby.getConnectionsClient(this) }
    private val endpointNames = ConcurrentHashMap<String, String>() // endpointId -> name
    private val connectedEndpoints = ConcurrentHashMap.newKeySet<String>()
    private val seenMessageIds = ConcurrentHashMap.newKeySet<String>()

    override fun onCreate() {
        super.onCreate()
        instance = this
        startForegroundServiceWithNotification()
        startAdvertisingAndDiscovery()
    }

    private fun startForegroundServiceWithNotification() {
        val channelId = "mesh_service"
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(NotificationChannel(channelId, "Mesh Service", NotificationManager.IMPORTANCE_LOW))
        }
        val notification = Notification.Builder(this, channelId)
            .setContentTitle("Offline Mesh")
            .setContentText("Mesh service running")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
        startForeground(1, notification)
    }

    private fun startAdvertisingAndDiscovery() {
        val advertisingOptions = AdvertisingOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build()
        connectionsClient.startAdvertising(
            /* name= */ android.os.Build.MODEL,
            /* serviceId= */ packageName,
            connectionLifecycleCallback,
            advertisingOptions
        )

        val discoveryOptions = DiscoveryOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build()
        connectionsClient.startDiscovery(
            packageName,
            endpointDiscoveryCallback,
            discoveryOptions
        )
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            // Automatically accept connections
            connectionsClient.acceptConnection(endpointId, payloadCallback)
            endpointNames[endpointId] = info.endpointName
            Log.d(TAG, "Initiated: $endpointId -> ${info.endpointName}")
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.isSuccess) {
                connectedEndpoints.add(endpointId)
                Log.d(TAG, "Connected to $endpointId")
            } else {
                connectedEndpoints.remove(endpointId)
                Log.d(TAG, "Connection failed $endpointId")
            }
        }

        override fun onDisconnected(endpointId: String) {
            connectedEndpoints.remove(endpointId)
            endpointNames.remove(endpointId)
            Log.d(TAG, "Disconnected $endpointId")
        }
    }

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            // request connection
            connectionsClient.requestConnection(android.os.Build.MODEL, endpointId, connectionLifecycleCallback)
            endpointNames[endpointId] = info.endpointName
            Log.d(TAG, "Found endpoint $endpointId -> ${info.endpointName}")
        }

        override fun onEndpointLost(endpointId: String) {
            endpointNames.remove(endpointId)
            Log.d(TAG, "Lost endpoint $endpointId")
        }
    }

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            try {
                if (payload.type == Payload.Type.BYTES) {
                    val bytes = payload.asBytes()!!
                    val msg = SosMessage.fromJsonBytes(bytes)
                    if (msg != null) {
                        if (seenMessageIds.add(msg.id)) {
                            Log.d(TAG, "New SOS ${msg.id} from ${msg.senderId} ttl=${msg.ttl}")
                            // TODO: store/display message to user / send to rescue servers if connected later
                            if (msg.ttl > 0) {
                                // forward with decremented TTL
                                val fwd = msg.copy(ttl = msg.ttl - 1)
                                forwardMessage(fwd, exceptEndpoint = endpointId)
                            }
                        } else {
                            Log.d(TAG, "Duplicate ${msg.id} ignored")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "payload error", e)
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            // can log progress
        }
    }

    // Broadcast from local user
    fun broadcastSos(msg: SosMessage) {
        // mark seen locally so we don't forward-back to ourselves
        seenMessageIds.add(msg.id)
        forwardMessage(msg, exceptEndpoint = null)
    }

    private fun forwardMessage(msg: SosMessage, exceptEndpoint: String?) {
        val bytes = msg.toJsonBytes()
        val payload = Payload.fromBytes(bytes)
        // send to all connected endpoints except the one we received from
        connectedEndpoints.forEach { ep ->
            if (ep != exceptEndpoint) {
                try {
                    connectionsClient.sendPayload(ep, payload)
                } catch (e: Exception) {
                    Log.w(TAG, "send failed to $ep", e)
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        connectionsClient.stopAllEndpoints()
        instance = null
    }
}
