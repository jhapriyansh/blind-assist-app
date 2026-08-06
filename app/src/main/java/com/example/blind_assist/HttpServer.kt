package com.example.blind_assist

import android.content.Context
import android.util.Log
import fi.iki.elonen.NanoHTTPD
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HttpServer(private val port: Int, private val appContext: Context) : NanoHTTPD(port) {

    companion object {
        private const val TAG = "HttpServer"
    }

    override fun serve(session: IHTTPSession): Response {
        Log.d(TAG, "Request: ${session.method} ${session.uri}")

        // Socket timeout is now set globally via httpServer.start(timeout) in BlindAssistService

        // Health check
        if (session.uri == "/" && session.method == Method.GET) {
            return newFixedLengthResponse(Response.Status.OK, "text/plain", "Blind Assist Server running")
        }

        if (session.uri == "/upload" && session.method == Method.POST) {
            try {
                // IMPORTANT: NanoHTTPD's socket stays open (HTTP keep-alive), so there is
                // no natural end-of-stream. We must read exactly Content-Length bytes —
                // never copyTo()/readBytes() the raw stream — or the read blocks until
                // the socket timeout fires (this was the cause of the hangs/timeouts).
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

// Analyze off the NanoHTTPD request thread so the HTTP response isn't delayed
                Thread {
                    NavigationDescriber.describe(file) { description ->
                        Log.d(TAG, "Description: $description")
                        ServerState.lastDescription.postValue(description)
                        TtsManager.speak(description)
                    }
                }.start()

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
}