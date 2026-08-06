# Blind Assist Server – Android HTTP + ML Kit Image Description

This Android app runs a lightweight HTTP server that accepts image uploads from an ESP32‑CAM (or any client) and uses on‑device **Google ML Kit Object Detection** to generate short, human‑readable descriptions of the scene. The app is designed to assist blind and visually impaired users by providing real‑time audio feedback about their surroundings.

## Features

- **HTTP Server** (port 8080) – receives `POST /upload` requests with raw JPEG image data.
- **mDNS Discovery** – the server broadcasts itself as `BlindAssistPhone._http._tcp.local.`, so the ESP32 can find it automatically.
- **Image Classification & Labeling** – uses ML Kit’s on‑device **Object Detection** to identify common objects (e.g., `"person"`, `"chair"`, `"car"`, `"dog"`).
- **Simple UI** – start/stop the server and view a log of uploaded images.

*(Future versions will include Text‑to‑Speech output and integration with fall detection.)*

## How It Works

1. The ESP32‑CAM captures an image and sends it to `http://<phone-ip>:8080/upload` via HTTP POST.
2. The Android app saves the image to internal storage and passes it to ML Kit.
3. ML Kit returns a list of detected objects with labels and confidence scores.
4. The app combines the labels into a concise description (e.g., *“I see a person, a chair, and a laptop.”*).
5. The description can be displayed in the UI, logged, or spoken aloud (TTS planned).

## Tech Stack

- **Kotlin** – Android app language.
- **NanoHTTPD** – embedded HTTP server.
- **JmDNS** – mDNS service registration.
- **Google ML Kit Object Detection** (`com.google.mlkit:object-detection:17.0.1`) – on‑device image recognition.

## Setup & Build

1. **Open the project** in Android Studio (Bumblebee or newer).
2. **Add your own `google-services.json`** if you plan to use Firebase (not required for ML Kit on‑device).
3. **Build the APK** – `Build → Build Bundle(s) / APK(s) → Build APK(s)`.
4. **Install** the APK on your Android phone (Android 7.0+).

## Usage

- Launch the app and tap **“Start Server”**.
- The server IP address will be displayed.
- From your computer, test the upload:
  ```bash
  curl -X POST --data-binary @image.jpg http://<phone-ip>:8080/upload
  ```
- The server will respond with `OK – <timestamp>.jpg` and log the detected objects.

## Dependencies (app/build.gradle.kts)

```kotlin
dependencies {
    implementation("org.nanohttpd:nanohttpd:2.3.1")
    implementation("org.jmdns:jmdns:3.5.5")
    implementation("com.google.mlkit:object-detection:17.0.1")
}
```

---

**Note:** The object‑detection feature is integrated but still under active development – descriptions may be improved in future releases.
