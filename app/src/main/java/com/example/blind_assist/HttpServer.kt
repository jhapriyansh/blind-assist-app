package com.example.blind_assist

import android.content.Context
import android.util.Log
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HttpServer(private val port: Int, private val appContext: Context) : NanoHTTPD(port) {

    companion object {
        private const val TAG = "HttpServer"
    }

    // Scoped to the server's lifetime; cancelled in stopServing()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun serve(session: IHTTPSession): Response {
        Log.d(TAG, "Request: ${session.method} ${session.uri}")

        if (session.uri == "/" && session.method == Method.GET) {
            return newFixedLengthResponse(Response.Status.OK, "text/plain", "Blind Assist Server running")
        }

        if (session.uri == "/upload" && session.method == Method.POST) {
            try {
                val contentLengthHeader = session.headers["content-length"]
                val contentLength = contentLengthHeader?.toIntOrNull()

                if (contentLength == null || contentLength <= 0) {
                    return newFixedLengthResponse(
                        Response.Status.BAD_REQUEST,
                        "text/plain",
                        "Missing or invalid Content-Length header"
                    )
                }

                val filename = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
                val file = File(appContext.filesDir, filename)

                FileOutputStream(file).use { output ->
                    val input = session.inputStream
                    val buffer = ByteArray(8192)
                    var remaining = contentLength
                    while (remaining > 0) {
                        val toRead = minOf(buffer.size, remaining)
                        val read = input.read(buffer, 0, toRead)
                        if (read == -1) {
                            throw java.io.IOException("Unexpected end of stream, $remaining bytes remaining")
                        }
                        output.write(buffer, 0, read)
                        remaining -= read
                    }
                }

                ServerState.addImage(file)
                Log.d(TAG, "Uploaded: $filename (size=${file.length()})")

                // Analyze + persist off the NanoHTTPD request thread so the response isn't delayed
                scope.launch {
                    NavigationDescriber.describe(file) { description ->
                        Log.d(TAG, "Description: $description")
                        ServerState.lastDescription.postValue(description)
                        TtsManager.speak(description)

                        scope.launch(Dispatchers.IO) {
                            val location = LocationHelper.getLastLocation(appContext)
                            val record = ImageRecord(
                                filePath = file.absolutePath,
                                description = description,
                                latitude = location?.latitude,
                                longitude = location?.longitude,
                                timestamp = System.currentTimeMillis()
                            )
                            AppDatabase.getInstance(appContext).imageDao().insert(record)
                            ImageRetention.enforceLimit(appContext)
                        }
                    }
                }

                return newFixedLengthResponse(Response.Status.OK, "text/plain", "OK - $filename")
            } catch (e: java.net.SocketTimeoutException) {
                Log.e(TAG, "Upload timeout", e)
                return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Upload timeout: ${e.message}")
            } catch (e: Exception) {
                Log.e(TAG, "Upload failed", e)
                return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Upload failed: ${e.message}")
            }
        }

        return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not Found")
    }

    /** Call this alongside NanoHTTPD's stop() to cancel any in-flight analysis coroutines. */
    fun stopServing() {
        scope.cancel()
    }
}
