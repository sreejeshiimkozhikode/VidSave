package com.vidsave.downloader.worker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.vidsave.downloader.R
import com.vidsave.downloader.data.local.VidSaveDatabase
import com.vidsave.downloader.data.storage.AudioExtractor
import com.vidsave.downloader.data.storage.MediaStoreSaver
import com.vidsave.downloader.domain.DownloadStatus
import com.vidsave.downloader.domain.MediaFormat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

class DownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_DOWNLOAD_ID = "download_id"
        const val CHANNEL_ID = "vidsave_downloads"
        private const val USER_AGENT = "VidSave/1.0 (Android; Authorized Media Downloader)"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val downloadId = inputData.getLong(KEY_DOWNLOAD_ID, -1L)
        if (downloadId <= 0L) return@withContext Result.failure()

        val dao = VidSaveDatabase.getInstance(applicationContext).downloadDao()
        val item = dao.getById(downloadId) ?: return@withContext Result.failure()

        createNotificationChannel()
        setForeground(buildForegroundInfo(downloadId.toInt(), item.title, item.progress))

        val tempDir = File(applicationContext.cacheDir, "active_downloads").apply { mkdirs() }
        val partFile = if (!item.tempFilePath.isNullOrBlank()) {
            File(item.tempFilePath)
        } else {
            File(tempDir, "download_${item.id}.part")
        }
        dao.updateWorkMeta(item.id, id.toString(), partFile.absolutePath)

        val existingBytes = if (partFile.exists()) partFile.length() else 0L
        if (!MediaStoreSaver.hasSufficientStorage(applicationContext, item.totalBytes - existingBytes)) {
            dao.updateStatus(
                item.id,
                DownloadStatus.FAILED.name,
                "Not enough free storage space on your device."
            )
            return@withContext Result.failure()
        }

        try {
            val requestBuilder = Request.Builder()
                .url(item.streamUrl)
                .header("User-Agent", USER_AGENT)

            if (existingBytes > 0L) {
                requestBuilder.header("Range", "bytes=$existingBytes-")
            }

            client.newCall(requestBuilder.build()).execute().use { response ->
                if (response.code == 401 || response.code == 403) {
                    dao.updateStatus(item.id, DownloadStatus.FAILED.name, "Download not permitted by the source server (HTTP ${response.code}).")
                    return@withContext Result.failure()
                }
                if (response.code == 404 || response.code == 410) {
                    dao.updateStatus(item.id, DownloadStatus.FAILED.name, "Video is no longer available (HTTP ${response.code}).")
                    return@withContext Result.failure()
                }
                if (!response.isSuccessful && response.code != 206) {
                    dao.updateStatus(item.id, DownloadStatus.FAILED.name, "Server error (HTTP ${response.code}). Tap Retry.")
                    return@withContext Result.failure()
                }

                val isResuming = response.code == 206 && existingBytes > 0L
                val body = response.body ?: throw IOException("Empty response body.")
                val contentLength = body.contentLength()
                val totalBytes = when {
                    isResuming && contentLength > 0L -> existingBytes + contentLength
                    contentLength > 0L -> contentLength
                    item.totalBytes > 0L -> item.totalBytes
                    else -> -1L
                }

                var downloaded = if (isResuming) existingBytes else 0L
                val buffer = ByteArray(64 * 1024)
                var lastUpdateMs = 0L

                FileOutputStream(partFile, isResuming).use { output ->
                    body.byteStream().use { input ->
                        while (true) {
                            if (isStopped) {
                                // Preserve .part file for pause/resume
                                return@withContext Result.success()
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastUpdateMs >= 350L) {
                                lastUpdateMs = now
                                val pct = if (totalBytes > 0L) {
                                    ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99)
                                } else {
                                    0
                                }
                                dao.updateProgress(
                                    id = item.id,
                                    status = DownloadStatus.DOWNLOADING.name,
                                    progress = pct,
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes
                                )
                                setForeground(buildForegroundInfo(downloadId.toInt(), item.title, pct))
                            }
                        }
                    }
                }

                // Local audio extraction if requested
                val finalLocalFile: File
                val finalFormat: MediaFormat
                if (item.extractAudioLocally) {
                    dao.updateProgress(
                        id = item.id,
                        status = DownloadStatus.EXTRACTING_AUDIO.name,
                        progress = 99,
                        downloadedBytes = downloaded,
                        totalBytes = totalBytes
                    )
                    setForeground(buildForegroundInfo(downloadId.toInt(), "Extracting audio: ${item.title}", 99))
                    val audioFile = File(tempDir, "audio_${item.id}.m4a")
                    AudioExtractor.extractAudioToM4a(partFile, audioFile)
                    partFile.delete()
                    finalLocalFile = audioFile
                    finalFormat = MediaFormat.M4A
                } else {
                    finalLocalFile = partFile
                    finalFormat = item.formatEnum()
                }

                // Read actual duration from local downloaded file
                val durationMs = runCatching {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(finalLocalFile.absolutePath)
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: item.durationMs
                    } finally {
                        retriever.release()
                    }
                }.getOrDefault(item.durationMs)

                // Save into MediaStore so it appears in Gallery / Music
                val savedUri = MediaStoreSaver.saveToMediaStore(
                    context = applicationContext,
                    sourceFile = finalLocalFile,
                    displayName = item.fileName,
                    format = finalFormat
                )
                val finalSize = finalLocalFile.length()
                finalLocalFile.delete()

                dao.markCompleted(
                    id = item.id,
                    mediaStoreUri = savedUri.toString(),
                    fileName = "${item.fileName.substringBeforeLast('.')}.${finalFormat.extension}",
                    finalSize = finalSize,
                    durationMs = durationMs
                )
                Result.success()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            dao.updateStatus(
                item.id,
                DownloadStatus.FAILED.name,
                "Download interrupted (${e.message ?: "network error"}). Tap Resume or Retry."
            )
            Result.failure()
        } catch (e: Exception) {
            dao.updateStatus(
                item.id,
                DownloadStatus.FAILED.name,
                e.message ?: "Unexpected error during download."
            )
            Result.failure()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                applicationContext.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = applicationContext.getString(R.string.notification_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundInfo(notificationId: Int, title: String, progress: Int): ForegroundInfo {
        val notification: Notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_splash_logo)
            .setContentTitle(title)
            .setContentText(if (progress in 1..99) "Downloading… $progress%" else "Preparing download…")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progress.coerceIn(0, 100), progress == 0)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }
}
