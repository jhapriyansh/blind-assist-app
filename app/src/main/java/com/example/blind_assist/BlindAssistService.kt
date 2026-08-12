package com.example.blind_assist

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class BlindAssistService : Service() {

    private var httpServer: HttpServer? = null

    companion object {
        private const val CHANNEL_ID = "blind_assist_channel"
        private const val NOTIFICATION_ID = 1001
        var isRunning = false

        fun startService(context: Context) {
            if (isRunning) return
            val intent = Intent(context, BlindAssistService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            if (!isRunning) return
            context.stopService(Intent(context, BlindAssistService::class.java))
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        TtsManager.init(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!isRunning) {
            startForeground(NOTIFICATION_ID, buildNotification())
            startServer()
            isRunning = true
            ServerState.isRunning.postValue(true)
            ServerState.statusMessage.postValue("Running on port 8080")
            val ip = NetworkUtils.getLocalIpAddress(this)
            ServerState.localIp.postValue(ip ?: "unknown")
            ServerState.refreshImages(this)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopServer()
        TtsManager.shutdown()
        isRunning = false
        ServerState.isRunning.postValue(false)
        ServerState.statusMessage.postValue("Stopped")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startServer() {
        try {
            httpServer = HttpServer(8080, this)
            // Set socket timeout to 5 minutes (300000ms) to allow for image uploads
            httpServer?.start(300000)
            MdnsHelper.start(this)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopServer() {
        httpServer?.stop()
        httpServer?.stopServing()
        httpServer = null
        MdnsHelper.stop()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Blind Assist Server",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Blind Assist Server")
            .setContentText("HTTP server running on port 8080")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}