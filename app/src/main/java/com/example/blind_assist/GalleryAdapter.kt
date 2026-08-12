package com.example.blind_assist

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GalleryAdapter(
    private var records: List<ImageRecord> = emptyList()
) : RecyclerView.Adapter<GalleryAdapter.ViewHolder>() {

    private val dateFormat = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.US)

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val thumbnail: ImageView = view.findViewById(R.id.thumbnail)
        val description: TextView = view.findViewById(R.id.description)
        val metadata: TextView = view.findViewById(R.id.metadata)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_image_record, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val record = records[position]

        // Coil decodes directly at target thumbnail size and manages its own
        // bounded memory cache — never holds full-resolution bitmaps around,
        // which is what keeps this RAM-safe for a device that also needs to
        // run on-device models.
        holder.thumbnail.load(File(record.filePath)) {
            size(300, 300)
            crossfade(true)
        }

        holder.description.text = record.description

        val locationText = if (record.latitude != null && record.longitude != null) {
            String.format(Locale.US, "%.5f, %.5f", record.latitude, record.longitude)
        } else {
            "Location unavailable"
        }
        holder.metadata.text = "${dateFormat.format(Date(record.timestamp))} • $locationText"
    }

    override fun getItemCount(): Int = records.size

    fun submitList(newRecords: List<ImageRecord>) {
        records = newRecords
        notifyDataSetChanged()
    }
}
