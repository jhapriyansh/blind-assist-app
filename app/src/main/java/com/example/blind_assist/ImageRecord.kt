package com.example.blind_assist

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "image_records")
data class ImageRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val filePath: String,
    val description: String,
    val latitude: Double?,
    val longitude: Double?,
    val timestamp: Long
)
