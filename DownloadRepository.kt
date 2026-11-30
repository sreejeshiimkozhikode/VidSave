package com.vidsave.downloader.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.vidsave.downloader.data.local.DownloadDao
import com.vidsave.downloader.data.local.DownloadEntity
import com.vidsave.downloader.data.storage.MediaStoreSaver
import com.vidsave.downloader.domain.DownloadStatus
import com.vidsave.downloader.domain.MediaStreamOption
import com.vidsave.downloader.domain.ResolvedMedia
import com.vidsave.downloader.domain.UrlValidator
import com.vidsave.downloader.worker.DownloadWorker
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.util.UUID

class DownloadRepository(
    private val context: Context,
    private val dao: DownloadDao
) {
    private val workManager = WorkManager.getInstance(context)

    fun observeActiveDownloads(): Flow<List<DownloadEntity>> = dao.observeActiveDownloads()

    fun observeCompletedDownloads(): Flow<List<DownloadEntity>> = dao.observeCompletedDownloads()

    suspend fun enqueueDownload(
        media: ResolvedMedia,
        option: MediaStreamOption,
        wifiOnly: Boolean
    ): Long {
        val safeBase = UrlValidator.sanitizeFileName(media.title)
        val fileName = "$safeBase.${option.format.extension}"

        val entity = DownloadEntity(
            title = media.title,
            sourceUrl = media.originalUrl,
            streamUrl = option.streamUrl,
            platform = media.platform.name,
            resolutionLabel = option.resolutionLabel,
            format = option.format.name,
            extractAudioLocally = option.extractAudioLocally,
            thumbnailUrl = media.thumbnailUrl,
            status = DownloadStatus.QUEUED.name,
            progress = 0,
            downloadedBytes = 0L,
            totalBytes = option.estimatedSizeBytes.coerceAtLeast(0L),
            durationMs = media.durationMs,
            fileName = fileName
        )

        val id = dao.insert(entity)
        startWork(id, wifiOnly)
        return id
    }

    suspend fun pauseDownload(entity: DownloadEntity) {
        entity.workId?.let { runCatching { workManager.cancelWorkById(UUID.fromString(it)) } }
        dao.updateStatus(entity.id, DownloadStatus.PAUSED.name, null)
    }

    suspend fun resumeOrRetryDownload(entity: DownloadEntity, wifiOnly: Boolean) {
        dao.updateStatus(entity.id, DownloadStatus.QUEUED.name, null)
        startWork(entity.id, wifiOnly)
    }

    suspend fun cancelDownload(entity: DownloadEntity) {
        entity.workId?.let { runCatching { workManager.cancelWorkById(UUID.fromString(it)) } }
        entity.tempFilePath?.let { runCatching { File(it).delete() } }
        dao.deleteById(entity.id)
    }

    suspend fun renameCompleted(entity: DownloadEntity, newTitleRaw: String) {
        val clean = UrlValidator.sanitizeFileName(newTitleRaw, entity.title)
        val ext = entity.formatEnum().extension
        val newFileName = "$clean.$ext"
        MediaStoreSaver.renameMediaStoreFile(context, entity.mediaStoreUri, newFileName)
        dao.rename(entity.id, clean, newFileName)
    }

    suspend fun deleteCompleted(entity: DownloadEntity) {
        MediaStoreSaver.deleteMediaStoreFile(context, entity.mediaStoreUri)
        dao.deleteById(entity.id)
    }

    suspend fun clearFailed() {
        dao.clearFailedAndCancelled()
    }

    private suspend fun startWork(downloadId: Long, wifiOnly: Boolean) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresStorageNotLow(true)
            .build()

        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(workDataOf(DownloadWorker.KEY_DOWNLOAD_ID to downloadId))
            .setConstraints(constraints)
            .addTag("vidsave_download_$downloadId")
            .build()

        dao.updateWorkMeta(downloadId, request.id.toString(), null)
        workManager.enqueue(request)
    }
}
