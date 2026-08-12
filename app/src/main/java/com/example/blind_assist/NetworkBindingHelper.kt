package com.example.blind_assist

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log

/**
 * Solves the "phone loses internet when connected to ESP32's isolated AP"
 * problem. Android only routes traffic through one "default" network at a
 * time; since the ESP32's AP has no internet path, Android would otherwise
 * either drop it or route everything (including Maps calls) nowhere.
 *
 * This binds THIS APP'S traffic specifically to the Wi-Fi network (the ESP32
 * AP) so HTTP calls to the ESP32 work, while system/other-app traffic
 * (and, if we later bind selectively, our own Maps calls) can still use
 * cellular data as the default route.
 *
 * Call bindToEspNetwork() once the phone is connected to the ESP32's SSID
 * (e.g., when starting BlindAssistService), and unbind() when stopping.
 */
object NetworkBindingHelper {
    private const val TAG = "NetworkBinding"
    private var boundNetwork: Network? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    fun bindToEspNetwork(context: Context, onBound: (Boolean) -> Unit) {
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE)
                as ConnectivityManager

        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            // Don't require internet capability — the ESP32's AP has none,
            // and that's expected; without this Android would refuse to
            // match this network at all.
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                Log.d(TAG, "Wi-Fi (ESP32 AP) network available, binding process to it")
                boundNetwork = network
                // Route this app's own socket traffic through this network,
                // regardless of what the system considers the "default".
                val bound = cm.bindProcessToNetwork(network)
                onBound(bound)
            }

            override fun onLost(network: Network) {
                Log.w(TAG, "Wi-Fi (ESP32 AP) network lost")
                boundNetwork = null
                cm.bindProcessToNetwork(null)
            }
        }

        networkCallback = callback
        cm.requestNetwork(request, callback)
    }

    fun unbind(context: Context) {
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE)
                as ConnectivityManager
        networkCallback?.let { cm.unregisterNetworkCallback(it) }
        cm.bindProcessToNetwork(null)
        boundNetwork = null
        networkCallback = null
    }
}
