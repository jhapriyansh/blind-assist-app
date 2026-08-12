package com.example.blind_assist

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch

class GalleryActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyText: View
    private lateinit var adapter: GalleryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gallery)

        recyclerView = findViewById(R.id.gallery_recycler)
        emptyText = findViewById(R.id.empty_text)

        adapter = GalleryAdapter()
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        loadRecords()
    }

    override fun onResume() {
        super.onResume()
        loadRecords() // refresh in case new images arrived while gallery was backgrounded
    }

    private fun loadRecords() {
        lifecycleScope.launch {
            val records = AppDatabase.getInstance(this@GalleryActivity).imageDao().getAll()
            adapter.submitList(records)
            emptyText.visibility = if (records.isEmpty()) View.VISIBLE else View.GONE
            recyclerView.visibility = if (records.isEmpty()) View.GONE else View.VISIBLE
        }
    }
}
