package com.example.navigate_downloader

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.navigate_downloader.adapter.DownloadsAdapter
import com.example.navigate_downloader.adapter.SearchResultAdapter
import com.example.navigate_downloader.manager.DownloadManager
import com.example.navigate_downloader.model.DownloadItem
import com.example.navigate_downloader.model.YouTubeVideo
import com.example.navigate_downloader.service.DownloadService
import com.example.navigate_downloader.utils.YouTubeSearchHelper
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var etSearch: EditText
    private lateinit var btnSearch: Button
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvEmpty: TextView
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var layoutSearch: View
    private lateinit var layoutDownloads: View
    private lateinit var layoutSettings: View

    private lateinit var searchAdapter: SearchResultAdapter
    private lateinit var activeAdapter: DownloadsAdapter
    private lateinit var historyAdapter: DownloadsAdapter

    private lateinit var rvActive: RecyclerView
    private lateinit var rvHistory: RecyclerView
    private lateinit var tvEmptyHistory: TextView
    private lateinit var etFolder: EditText
    private lateinit var btnSelectFolder: Button
    private lateinit var tvYtdlpVersion: TextView
    private lateinit var btnUpdateYtdlp: Button

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(this, "Permiso de notificaciones requerido", Toast.LENGTH_SHORT).show()
        }
    }

    private val folderPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val path = getPathFromUri(uri)
            if (path != null) {
                etFolder.setText(path)
                DownloadManager.setDownloadFolder(path)
            } else {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                etFolder.setText(uri.toString())
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        setupSearch()
        setupBottomNav()
        setupDownloadsTab()
        setupSettingsTab()
        observeDownloads()
        requestNotificationPermission()
    }

    private fun initViews() {
        layoutSearch = findViewById(R.id.layoutSearch)
        layoutDownloads = findViewById(R.id.layoutDownloads)
        layoutSettings = findViewById(R.id.layoutSettings)
        bottomNav = findViewById(R.id.bottomNavigation)

        etSearch = layoutSearch.findViewById(R.id.etSearch)
        btnSearch = layoutSearch.findViewById(R.id.btnSearch)
        recyclerView = layoutSearch.findViewById(R.id.recyclerView)
        progressBar = layoutSearch.findViewById(R.id.progressBar)
        tvEmpty = layoutSearch.findViewById(R.id.tvEmpty)

        rvActive = layoutDownloads.findViewById(R.id.rvActiveDownloads)
        rvHistory = layoutDownloads.findViewById(R.id.rvHistory)
        tvEmptyHistory = layoutDownloads.findViewById(R.id.tvEmptyHistory)

        etFolder = layoutSettings.findViewById(R.id.etDownloadFolder)
        btnSelectFolder = layoutSettings.findViewById(R.id.btnSelectFolder)
        tvYtdlpVersion = layoutSettings.findViewById(R.id.tvYtdlpVersion)
        btnUpdateYtdlp = layoutSettings.findViewById(R.id.btnUpdateYtdlp)
    }

    private fun setupSearch() {
        searchAdapter = SearchResultAdapter(emptyList()) { video ->
            showDownloadDialog(video)
        }
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = searchAdapter

        btnSearch.setOnClickListener { performSearch() }
        etSearch.setOnEditorActionListener { _, _, _ ->
            performSearch()
            true
        }
    }

    private fun setupBottomNav() {
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_search -> {
                    layoutSearch.visibility = View.VISIBLE
                    layoutDownloads.visibility = View.GONE
                    layoutSettings.visibility = View.GONE
                    true
                }
                R.id.nav_downloads -> {
                    layoutSearch.visibility = View.GONE
                    layoutDownloads.visibility = View.VISIBLE
                    layoutSettings.visibility = View.GONE
                    true
                }
                R.id.nav_settings -> {
                    layoutSearch.visibility = View.GONE
                    layoutDownloads.visibility = View.GONE
                    layoutSettings.visibility = View.VISIBLE
                    true
                }
                else -> false
            }
        }
    }

    private fun setupDownloadsTab() {
        activeAdapter = DownloadsAdapter(
            onCancel = { item -> DownloadManager.cancelDownload(item.id) },
            onRemove = { /* active items can't be removed */ }
        )
        rvActive.layoutManager = LinearLayoutManager(this)
        rvActive.adapter = activeAdapter

        historyAdapter = DownloadsAdapter(
            onCancel = { /* history items can't be cancelled */ },
            onRemove = { item -> DownloadManager.removeFromHistory(item.id) }
        )
        rvHistory.layoutManager = LinearLayoutManager(this)
        rvHistory.adapter = historyAdapter

        layoutDownloads.findViewById<Button>(R.id.btnClearHistory).setOnClickListener {
            DownloadManager.clearHistory()
        }
    }

    private fun setupSettingsTab() {
        etFolder.setText(DownloadManager.getDownloadFolder())
        btnSelectFolder.setOnClickListener {
            folderPickerLauncher.launch(null)
        }

        lifecycleScope.launch {
            try {
                val ver = com.yausername.youtubedl_android.YoutubeDL.getInstance()
                    .version(this@MainActivity)
                tvYtdlpVersion.text = "Versión: $ver"
            } catch (e: Exception) {
                tvYtdlpVersion.text = "Versión: no disponible"
            }
        }

        btnUpdateYtdlp.setOnClickListener {
            btnUpdateYtdlp.isEnabled = false
            btnUpdateYtdlp.text = "Actualizando..."
            lifecycleScope.launch {
                try {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        com.yausername.youtubedl_android.YoutubeDL.getInstance()
                            .updateYoutubeDL(
                                this@MainActivity,
                                com.yausername.youtubedl_android.YoutubeDL.UpdateChannel.MASTER
                            )
                    }
                    val ver = com.yausername.youtubedl_android.YoutubeDL.getInstance()
                        .version(this@MainActivity)
                    if (ver != null) {
                        DownloaderApp.saveVersion(this@MainActivity, ver)
                    }
                    tvYtdlpVersion.text = "Versión: $ver"
                    android.widget.Toast.makeText(this@MainActivity,
                        "yt-dlp actualizado", android.widget.Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    val msg = e.message ?: "revise conexión de red"
                    android.widget.Toast.makeText(this@MainActivity,
                        "Error: $msg", android.widget.Toast.LENGTH_LONG).show()
                } finally {
                    btnUpdateYtdlp.isEnabled = true
                    btnUpdateYtdlp.text = "Actualizar yt-dlp"
                }
            }
        }
    }

    private fun observeDownloads() {
        lifecycleScope.launch {
            DownloadManager.activeDownloads.collect { items ->
                activeAdapter.updateData(items)
            }
        }
        lifecycleScope.launch {
            DownloadManager.history.collect { items ->
                historyAdapter.updateData(items)
                tvEmptyHistory.visibility =
                    if (items.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun performSearch(): Boolean {
        val query = etSearch.text.toString().trim()
        if (query.isEmpty()) {
            Toast.makeText(this, "Ingresa un título de canción", Toast.LENGTH_SHORT).show()
            return false
        }
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(etSearch.windowToken, 0)
        etSearch.clearFocus()
        progressBar.visibility = ProgressBar.VISIBLE
        tvEmpty.visibility = TextView.GONE
        recyclerView.visibility = RecyclerView.GONE

        lifecycleScope.launch {
            try {
                val results = withContext(Dispatchers.IO) {
                    YouTubeSearchHelper.search(query)
                }
                progressBar.visibility = ProgressBar.GONE
                if (results.isEmpty()) {
                    tvEmpty.visibility = TextView.VISIBLE
                    tvEmpty.text = "Sin resultados"
                } else {
                    recyclerView.visibility = RecyclerView.VISIBLE
                    searchAdapter.updateData(results)
                }
            } catch (e: Exception) {
                progressBar.visibility = ProgressBar.GONE
                tvEmpty.visibility = TextView.VISIBLE
                tvEmpty.text = "Error: ${e.message}"
            }
        }
        return true
    }

    private fun showDownloadDialog(video: YouTubeVideo) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_download_options, null)
        val tvTitle: TextView = dialogView.findViewById(R.id.dialogTitle)
        val btnVideo: Button = dialogView.findViewById(R.id.btnDownloadVideo)
        val btnAudio: Button = dialogView.findViewById(R.id.btnDownloadAudio)

        tvTitle.text = "Descargar: ${video.title}"

        val dialog = MaterialAlertDialogBuilder(this)
            .setView(dialogView)
            .setCancelable(true)
            .show()

        btnVideo.setOnClickListener {
            dialog.dismiss()
            DownloadManager.startDownload(video.title, video.videoUrl, DownloadService.TYPE_VIDEO)
            Toast.makeText(this, "Descarga de video iniciada", Toast.LENGTH_SHORT).show()
        }

        btnAudio.setOnClickListener {
            dialog.dismiss()
            DownloadManager.startDownload(video.title, video.videoUrl, DownloadService.TYPE_AUDIO)
            Toast.makeText(this, "Descarga de audio iniciada", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getPathFromUri(uri: android.net.Uri): String? {
        val docId = try {
            androidx.documentfile.provider.DocumentFile.fromSingleUri(this, uri)?.name
        } catch (e: Exception) {
            null
        }
        if (docId != null) {
            val parts = docId.split(":")
            if (parts.size >= 2) {
                return "/storage/${parts[0]}/${parts[1]}"
            }
            return "/storage/emulated/0/$docId"
        }
        return null
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
