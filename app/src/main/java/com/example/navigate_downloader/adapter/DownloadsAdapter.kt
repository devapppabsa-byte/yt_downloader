package com.example.navigate_downloader.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.navigate_downloader.R
import com.example.navigate_downloader.model.DownloadItem
import com.example.navigate_downloader.model.DownloadStatus

class DownloadsAdapter(
    private var items: List<DownloadItem> = emptyList(),
    private val onCancel: (DownloadItem) -> Unit,
    private val onRemove: (DownloadItem) -> Unit
) : RecyclerView.Adapter<DownloadsAdapter.ViewHolder>() {

    fun updateData(newItems: List<DownloadItem>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_download, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvDownloadTitle)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvDownloadStatus)
        private val tvType: TextView = itemView.findViewById(R.id.tvDownloadType)
        private val progressContainer: View = itemView.findViewById(R.id.progressContainer)
        private val progressBar: ProgressBar = itemView.findViewById(R.id.progressBar)
        private val tvProgress: TextView = itemView.findViewById(R.id.tvProgressPercent)
        private val btnCancel: ImageButton = itemView.findViewById(R.id.btnCancelDownload)
        private val btnRemove: ImageButton = itemView.findViewById(R.id.btnRemoveDownload)

        fun bind(item: DownloadItem) {
            tvTitle.text = item.videoTitle
            tvType.text = if (item.type == "video") "MP4" else "MP3"

            when (item.status) {
                DownloadStatus.DOWNLOADING -> {
                    tvStatus.text = "Descargando..."
                    progressContainer.visibility = View.VISIBLE
                    tvProgress.text = "${item.progress}%"
                    progressBar.progress = item.progress
                    btnCancel.visibility = View.VISIBLE
                    btnRemove.visibility = View.GONE
                }
                DownloadStatus.QUEUED -> {
                    tvStatus.text = "En cola"
                    progressContainer.visibility = View.VISIBLE
                    tvProgress.text = "0%"
                    progressBar.progress = 0
                    btnCancel.visibility = View.VISIBLE
                    btnRemove.visibility = View.GONE
                }
                DownloadStatus.PAUSED -> {
                    tvStatus.text = "Pausada"
                    progressContainer.visibility = View.VISIBLE
                    tvProgress.text = "${item.progress}%"
                    progressBar.progress = item.progress
                    btnCancel.visibility = View.VISIBLE
                    btnRemove.visibility = View.GONE
                }
                DownloadStatus.COMPLETED -> {
                    tvStatus.text = "Completada"
                    progressContainer.visibility = View.GONE
                    btnCancel.visibility = View.GONE
                    btnRemove.visibility = View.VISIBLE
                }
                DownloadStatus.FAILED -> {
                    val err = item.errorMessage?.take(60) ?: "Error"
                    tvStatus.text = "Error: $err"
                    progressContainer.visibility = View.GONE
                    btnCancel.visibility = View.GONE
                    btnRemove.visibility = View.VISIBLE
                }
                DownloadStatus.CANCELLED -> {
                    tvStatus.text = "Cancelada"
                    progressContainer.visibility = View.GONE
                    btnCancel.visibility = View.GONE
                    btnRemove.visibility = View.VISIBLE
                }
            }

            btnCancel.setOnClickListener { onCancel(item) }
            btnRemove.setOnClickListener { onRemove(item) }
        }
    }
}
