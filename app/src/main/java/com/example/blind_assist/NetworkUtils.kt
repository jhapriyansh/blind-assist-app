package com.example.blind_assist

import android.content.Context
import android.net.wifi.WifiManager
import java.net.NetworkInterface
import java.util.Collections

object NetworkUtils {
    fun getLocalIpAddress(context: Context): String? {
        // First, try Wi-Fi manager (works when Wi‑Fi is on and connected)
        try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val ip = wifiManager.connectionInfo?.ipAddress
            if (ip != null && ip != 0) {
                return String.format("%d.%d.%d.%d", ip and 0xff, ip shr 8 and 0xff, ip shr 16 and 0xff, ip shr 24 and 0xff)
            }
        } catch (e: Exception) {
            // fall through
        }

        // Fallback: enumerate network interfaces and pick the first non‑loopback IPv4 address
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            for (iface in Collections.list(interfaces)) {
                val addresses = Collections.list(iface.inetAddresses)
                for (addr in addresses) {
                    if (!addr.isLoopbackAddress && addr.hostAddress?.contains(':') == false) {
                        return addr.hostAddress
                    }
                }
            }
        } catch (e: Exception) {
            // ignore
        }
        return null
    }
}