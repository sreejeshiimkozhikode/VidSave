package com.vidsave.downloader.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {

    @Query("SELECT * FROM downloads WHERE status IN ('QUEUED', 'DOWNLOADING', 'EXTRACTING_AUDIO', 'PAUSED', 'FAILED') ORDER BY updatedAt DESC")
    fun observeActiveDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status = 'COMPLETED' ORDER BY createdAt DESC")
    fun observeCompletedDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DownloadEntity): Long

    @Query(
        "UPDATE downloads SET status = :status, progress = :progress, downloadedBytes = :downloadedBytes, " +
            "totalBytes = :totalBytes, errorMessage = :errorMessage, updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun updateProgress(
        id: Long,
        status: String,
        progress: Int,
        downloadedBytes: Long,
        totalBytes: Long,
        errorMessage: String? = null,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE downloads SET status = :status, errorMessage = :errorMessage, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(
        id: Long,
        status: String,
        errorMessage: String? = null,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE downloads SET workId = :workId, tempFilePath = :tempFilePath, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateWorkMeta(
        id: Long,
        workId: String?,
        tempFilePath: String?,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        "UPDATE downloads SET status = 'COMPLETED', progress = 100, downloadedBytes = :finalSize, " +
            "totalBytes = :finalSize, mediaStoreUri = :mediaStoreUri, fileName = :fileName, " +
            "durationMs = :durationMs, tempFilePath = NULL, errorMessage = NULL, updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun markCompleted(
        id: Long,
        mediaStoreUri: String,
        fileName: String,
        finalSize: Long,
        durationMs: Long,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE downloads SET title = :newTitle, fileName = :newFileName, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rename(
        id: Long,
        newTitle: String,
        newFileName: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads WHERE status IN ('FAILED', 'CANCELLED')")
    suspend fun clearFailedAndCancelled()
}
