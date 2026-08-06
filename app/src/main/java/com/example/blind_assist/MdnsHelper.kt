package com.example.blind_assist

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Log
import java.net.InetAddress
import java.util.concurrent.Executors
import javax.jmdns.JmDNS
import javax.jmdns.ServiceInfo

object MdnsHelper {
    private const val TAG = "MdnsHelper"
    private var jmdns: JmDNS? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private val executor = Executors.newSingleThreadExecutor()

    fun start(context: Context) {
        executor.execute {
            try {
                val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                multicastLock = wifiManager.createMulticastLock("mdns_lock")
                multicastLock?.setReferenceCounted(true)
                multicastLock?.acquire()

                val ip = NetworkUtils.getLocalIpAddress(context) ?: return@execute
                jmdns = JmDNS.create(InetAddress.getByName(ip))

                val serviceInfo = ServiceInfo.create(
                    "_http._tcp.local.",
                    "BlindAssistPhone",
                    8080,
                    "path=/upload"
                )
                jmdns?.registerService(serviceInfo)
                Log.i(TAG, "mDNS service registered on $ip:8080")
            } catch (e: Exception) {
                Log.e(TAG, "mDNS start error", e)
            }
        }
    }

    fun stop() {
        executor.execute {
            try {
                jmdns?.unregisterAllServices()
                jmdns?.close()
                multicastLock?.release()
            } catch (e: Exception) {
                Log.e(TAG, "mDNS stop error", e)
            }
            jmdns = null
            multicastLock = null
        }
    }
}