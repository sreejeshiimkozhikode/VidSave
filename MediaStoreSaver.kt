package com.vidsave.downloader.data.storage

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import com.vidsave.downloader.domain.MediaFormat
import java.io.File
import java.io.IOException

object MediaStoreSaver {

    private const val MIN_SAFETY_BUFFER_BYTES = 50L * 1024L * 1024L // 50 MB

    fun hasSufficientStorage(context: Context, requiredBytes: Long): Boolean {
        val stat = StatFs(context.filesDir.absolutePath)
        val available = stat.availableBytes
        val needed = if (requiredBytes > 0L) requiredBytes + MIN_SAFETY_BUFFER_BYTES else MIN_SAFETY_BUFFER_BYTES
        return available >= needed
    }

    fun getAvailableStorageBytes(context: Context): Long {
        return StatFs(context.filesDir.absolutePath).availableBytes
    }

    /**
     * Saves a downloaded video or audio file into Android MediaStore (Android 10+ scoped storage)
     * so it is immediately visible in the device Gallery / Music library.
     */
    @Throws(IOException::class)
    fun saveToMediaStore(
        context: Context,
        sourceFile: File,
        displayName: String,
        format: MediaFormat
    ): Uri {
        val resolver = context.contentResolver
        val isAudio = format == MediaFormat.M4A || format == MediaFormat.MP3
        val collection = if (isAudio) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }

        val relativeDir = if (isAudio) {
            "${Environment.DIRECTORY_MUSIC}/VidSave"
        } else {
            "${Environment.DIRECTORY_MOVIES}/VidSave"
        }

        val finalName = if (displayName.endsWith(".${format.extension}", ignoreCase = true)) {
            displayName
        } else {
            "$displayName.${format.extension}"
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, finalName)
            put(MediaStore.MediaColumns.MIME_TYPE, format.mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val uri = resolver.insert(collection, values)
            ?: throw IOException("Failed to create MediaStore entry for $finalName")

        try {
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
            } ?: throw IOException("Unable to open output stream for MediaStore URI")

            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return uri
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }

    fun renameMediaStoreFile(context: Context, uriString: String?, newFileName: String): Boolean {
        if (uriString.isNullOrBlank()) return false
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, newFileName)
            }
            context.contentResolver.update(Uri.parse(uriString), values, null, null) > 0
        }.getOrDefault(false)
    }

    fun deleteMediaStoreFile(context: Context, uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        return runCatching {
            context.contentResolver.delete(Uri.parse(uriString), null, null) > 0
        }.getOrDefault(false)
    }

    fun createShareIntent(uriString: String, mimeType: String, title: String): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, Uri.parse(uriString))
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
