package com.example.blind_assist

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var ipText: TextView
    private lateinit var startButton: Button
    private lateinit var stopButton: Button

    // Views for description + manual speak
    private lateinit var descriptionText: TextView
    private lateinit var speakButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.status_text)
        ipText = findViewById(R.id.ip_text)
        startButton = findViewById(R.id.start_button)
        stopButton = findViewById(R.id.stop_button)
        descriptionText = findViewById(R.id.description_text)
        speakButton = findViewById(R.id.speak_button)

        // Notification permission (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }

        // Location permission, needed to tag captured images with coordinates
        val locationPermissions = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (locationPermissions.any {
                ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
            }) {
            ActivityCompat.requestPermissions(this, locationPermissions, 1002)
        }

        startButton.setOnClickListener {
            BlindAssistService.startService(this)
        }

        stopButton.setOnClickListener {
            BlindAssistService.stopService(this)
        }

        speakButton.setOnClickListener {
            TtsManager.speak(ServerState.lastDescription.value ?: "")
        }

        findViewById<Button>(R.id.gallery_button).setOnClickListener {
            startActivity(Intent(this, GalleryActivity::class.java))
        }

        ServerState.isRunning.observe(this) { running ->
            updateUi(running)
        }
        ServerState.localIp.observe(this) { ip ->
            ipText.text = if (ip.isNullOrEmpty() || ip == "unknown")
                "IP: Not available (check Wi‑Fi)"
            else
                "IP: $ip"
        }
        ServerState.statusMessage.observe(this) { message ->
            statusText.text = "Status: $message"
        }
        ServerState.lastDescription.observe(this) { desc ->
            descriptionText.text = desc
        }

        ipText.text = "IP: ${NetworkUtils.getLocalIpAddress(this) ?: "Unknown"}"
    }

    private fun updateUi(running: Boolean) {
        startButton.isEnabled = !running
        stopButton.isEnabled = running
    }
}