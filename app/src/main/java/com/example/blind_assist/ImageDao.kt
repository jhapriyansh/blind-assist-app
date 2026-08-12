package com.example.blind_assist

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ImageDao {
    @Insert
    suspend fun insert(record: ImageRecord): Long

    @Query("SELECT * FROM image_records ORDER BY timestamp DESC")
    suspend fun getAll(): List<ImageRecord>

    @Query("SELECT * FROM image_records ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatest(): ImageRecord?

    // Records beyond the most recent [keepCount] — candidates for deletion
    @Query("SELECT * FROM image_records ORDER BY timestamp DESC LIMIT -1 OFFSET :keepCount")
    suspend fun getOlderThan(keepCount: Int): List<ImageRecord>

    @Delete
    suspend fun delete(record: ImageRecord)
}
