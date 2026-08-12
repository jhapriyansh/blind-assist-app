package com.example.blind_assist

import android.content.Context
import android.util.Log
import java.io.File

/**
 * Keeps only the most recent N image files + DB records on disk, so storage
 * (and eventually RAM used to browse the gallery) never grows unbounded.
 * This runs after every upload; it operates on disk files, not in-memory
 * bitmaps — RAM safety for viewing is handled separately via Coil in
 * GalleryAdapter, which decodes at thumbnail size and never holds full-res
 * bitmaps.
 */
object ImageRetention {
    private const val TAG = "ImageRetention"
    private const val MAX_KEPT_IMAGES = 30 // tune based on available storage

    suspend fun enforceLimit(context: Context) {
        try {
            val dao = AppDatabase.getInstance(context).imageDao()
            val stale = dao.getOlderThan(MAX_KEPT_IMAGES)
            for (record in stale) {
                val file = File(record.filePath)
                if (file.exists()) file.delete()
                dao.delete(record)
            }
            if (stale.isNotEmpty()) {
                Log.d(TAG, "Cleaned up ${stale.size} old image(s)")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Retention cleanup failed", e)
        }
    }
}
