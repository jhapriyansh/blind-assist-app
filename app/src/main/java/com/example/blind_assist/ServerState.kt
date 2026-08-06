package com.example.blind_assist

import android.content.Context
import androidx.lifecycle.MutableLiveData
import java.io.File

object ServerState {
    val isRunning = MutableLiveData(false)
    val statusMessage = MutableLiveData("Stopped")
    val localIp = MutableLiveData("")

    val lastDescription = MutableLiveData("No image processed yet")

    private val _uploadedImages = mutableListOf<File>()
    val uploadedImages: List<File> get() = _uploadedImages.toList()

    fun refreshImages(context: Context) {
        val files = context.filesDir.listFiles { file ->
            file.extension in setOf("jpg", "jpeg", "png")
        }
        _uploadedImages.clear()
        if (files != null) {
            // Sort by last modified descending and take up to 5
            val sorted = files.sortedByDescending { it.lastModified() }
            _uploadedImages.addAll(sorted.take(5))
        }
    }

    fun addImage(file: File) {
        _uploadedImages.add(0, file)
        if (_uploadedImages.size > 5) {
            _uploadedImages.removeAt(_uploadedImages.size - 1)
        }
    }
}