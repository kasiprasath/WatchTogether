package com.watchtogether.network.wifidirect

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import androidx.core.content.IntentCompat
import com.watchtogether.debug.AppLogger
import com.watchtogether.debug.LogTag

class WifiDirectBroadcastReceiver(
    private val wifiDirectManager: WifiDirectManager,
    private val manager: WifiP2pManager?,
    private val channel: WifiP2pManager.Channel?
) : BroadcastReceiver() {

    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                val state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
                if (state != WifiP2pManager.WIFI_P2P_STATE_ENABLED) {
                    wifiDirectManager.updateConnectionState(
                        WifiDirectManager.ConnectionState.Error("Wi-Fi Direct is not enabled")
                    )
                    AppLogger.w(LogTag.WIFI_DIRECT, "Wi-Fi Direct is not enabled")
                } else {
                    AppLogger.d(LogTag.WIFI_DIRECT, "Wi-Fi Direct is enabled")
                }
            }

            WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                manager?.requestPeers(channel, wifiDirectManager.peerListListener)
            }

            WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                val p2pInfo = IntentCompat.getParcelableExtra(
                    intent,
                    WifiP2pManager.EXTRA_WIFI_P2P_INFO,
                    WifiP2pInfo::class.java
                )

                if (p2pInfo?.groupFormed == true) {
                    manager?.requestConnectionInfo(channel, wifiDirectManager.connectionInfoListener)
                } else {
                    AppLogger.d(LogTag.WIFI_DIRECT, "Wi-Fi Direct disconnected by remote")
                    wifiDirectManager.updateConnectionState(
                        WifiDirectManager.ConnectionState.Disconnected
                    )
                    // Clear persistent groups so next connection triggers invitation
                    wifiDirectManager.clearPersistentGroupsPublic()
                }
            }

            WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION -> {
                val device = IntentCompat.getParcelableExtra(
                    intent,
                    WifiP2pManager.EXTRA_WIFI_P2P_DEVICE,
                    WifiP2pDevice::class.java
                )
                device?.let { wifiDirectManager.updateThisDevice(it) }
            }
        }
    }

    companion object
}
