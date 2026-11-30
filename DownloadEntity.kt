package com.vidsave.downloader.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.vidsave.downloader.domain.DownloadStatus
import com.vidsave.downloader.domain.MediaFormat
import com.vidsave.downloader.domain.Platform

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val sourceUrl: String,
    val streamUrl: String,
    val platform: String,
    val resolutionLabel: String,
    val format: String,
    val extractAudioLocally: Boolean = false,
    val thumbnailUrl: String? = null,
    val status: String = DownloadStatus.QUEUED.name,
    val progress: Int = 0,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val durationMs: Long = 0L,
    val mediaStoreUri: String? = null,
    val tempFilePath: String? = null,
    val fileName: String,
    val errorMessage: String? = null,
    val workId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun platformEnum(): Platform = runCatching { Platform.valueOf(platform) }.getOrDefault(Platform.PUBLIC_WEB)
    fun statusEnum(): DownloadStatus = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.QUEUED)
    fun formatEnum(): MediaFormat = runCatching { MediaFormat.valueOf(format) }.getOrDefault(MediaFormat.MP4)
}
