package dev.sumanth.spd.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import dev.sumanth.spd.MainActivity
import dev.sumanth.spd.model.AppStatus
import dev.sumanth.spd.model.DownloadStatus
import dev.sumanth.spd.utils.DownloadManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.CancellationException
import com.arthenica.ffmpegkit.FFmpegKit

class DownloadService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + Job())
    private var downloadJob: Job? = null

    companion object {
        private const val CHANNEL_ID = "download_channel"
        private const val NOTIFICATION_ID = 1
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_DOWNLOAD_PATH = "EXTRA_DOWNLOAD_PATH"
        const val EXTRA_CONVERT_TO_MP3 = "EXTRA_CONVERT_TO_MP3"
        const val EXTRA_CREATE_SUBFOLDER = "EXTRA_CREATE_SUBFOLDER"
        const val EXTRA_PLAYLIST_NAME = "EXTRA_PLAYLIST_NAME"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        FFmpegKit.cancel()
        DownloadManager.client.dispatcher.cancelAll()
        cleanupDownloadingState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val path = intent.getStringExtra(EXTRA_DOWNLOAD_PATH) ?: return START_NOT_STICKY
                val convert = intent.getBooleanExtra(EXTRA_CONVERT_TO_MP3, false)
                val createSubfolder = intent.getBooleanExtra(EXTRA_CREATE_SUBFOLDER, true)
                val playlistName = intent.getStringExtra(EXTRA_PLAYLIST_NAME)
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(NOTIFICATION_ID, createNotification("Preparing download..."), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                } else {
                    startForeground(NOTIFICATION_ID, createNotification("Preparing download..."))
                }
                
                startDownloads(path, convert, createSubfolder, playlistName)
            }
            ACTION_STOP -> {
                stopDownloads()
            }
        }
        return START_NOT_STICKY
    }

    private fun startDownloads(downloadPath: String, convertToMp3: Boolean, createSubfolder: Boolean, playlistName: String?) {
        downloadJob?.cancel()
        downloadJob = serviceScope.launch {
            DownloadState.appStatus = AppStatus.DOWNLOADING
            val selectedTracks = DownloadState.tracks.filter { it.isSelected && it.status != DownloadStatus.COMPLETE }
            var processedCount = 0
            val totalToDownload = selectedTracks.size

            try {
                for ((i, track) in DownloadState.tracks.withIndex()) {
                    ensureActive()
                    if (!track.isSelected) continue
                    if (track.status == DownloadStatus.COMPLETE) continue

                    processedCount++
                    DownloadState.currentTrackIndex = i
                    DownloadState.tracks[i] = track.copy(status = DownloadStatus.DOWNLOADING)
                    
                    updateNotification(processedCount, totalToDownload, track.title)

                    try {
                        val fileMeta = DownloadManager.getFileMeta(track.title, track.artist)
                        ensureActive()
                        DownloadManager.downloadFile(
                            this@DownloadService,
                            fileMeta.url,
                            downloadPath,
                            DownloadManager.sanitizeFilename(track.title),
                            fileMeta.extention,
                            convertToMp3,
                            track.artist,
                            track.imageUrl,
                            createSubfolder,
                            playlistName
                        )
                        ensureActive()
                        DownloadState.tracks[i] = track.copy(status = DownloadStatus.COMPLETE)
                    } catch (e: Exception) {
                        if (e is CancellationException || !isActive) throw CancellationException("Download cancelled")
                        e.printStackTrace()
                        DownloadState.tracks[i] = track.copy(status = DownloadStatus.FAILED)
                    }
                }
                DownloadState.appStatus = AppStatus.DOWNLOADING_COMPLETE
            } finally {
                cleanupDownloadingState()
                stopForeground(true)
                stopSelf()
            }
        }
    }

    private fun stopDownloads() {
        downloadJob?.cancel()
        FFmpegKit.cancel()
        DownloadManager.client.dispatcher.cancelAll()
        cleanupDownloadingState()
        stopForeground(true)
        stopSelf()
    }

    private fun cleanupDownloadingState() {
        for (i in DownloadState.tracks.indices) {
            if (DownloadState.tracks[i].status == DownloadStatus.DOWNLOADING) {
                DownloadState.tracks[i] = DownloadState.tracks[i].copy(status = DownloadStatus.IDLE)
            }
        }
        DownloadState.currentTrackIndex = -1
        if (DownloadState.appStatus == AppStatus.DOWNLOADING) {
            DownloadState.appStatus = AppStatus.SCRAPING_COMPLETE
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Downloads",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(title: String, content: String = "", progress: Int = 0, total: Int = 0): android.app.Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .apply { if (content.isNotEmpty()) setContentText(content) }

        if (total > 0) {
            builder.setProgress(total, progress, false)
        }

        return builder.build()
    }

    private fun updateNotification(current: Int, total: Int, trackName: String) {
        val title = "Downloading ($current/$total)"
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, createNotification(title, trackName, current, total))
    }
}
