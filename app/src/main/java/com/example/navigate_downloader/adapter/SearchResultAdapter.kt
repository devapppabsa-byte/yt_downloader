package com.example.navigate_downloader.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.navigate_downloader.R
import com.example.navigate_downloader.model.YouTubeVideo

class SearchResultAdapter(
    private var items: List<YouTubeVideo> = emptyList(),
    private val onItemClick: (YouTubeVideo) -> Unit
) : RecyclerView.Adapter<SearchResultAdapter.ViewHolder>() {

    fun updateData(newItems: List<YouTubeVideo>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_search_result, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.bind(item)
        holder.itemView.setOnClickListener { onItemClick(item) }
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val thumbnail: ImageView = itemView.findViewById(R.id.ivThumbnail)
        private val title: TextView = itemView.findViewById(R.id.tvTitle)
        private val channel: TextView = itemView.findViewById(R.id.tvChannel)
        private val duration: TextView = itemView.findViewById(R.id.tvDuration)

        fun bind(video: YouTubeVideo) {
            title.text = video.title
            channel.text = video.channel
            duration.text = video.duration

            Glide.with(itemView.context)
                .load(video.thumbnailUrl)
                .centerCrop()
                .into(thumbnail)
        }
    }
}
