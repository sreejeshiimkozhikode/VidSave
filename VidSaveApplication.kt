package com.vidsave.downloader

import android.app.Application
import com.vidsave.downloader.data.DownloadRepository
import com.vidsave.downloader.data.local.SettingsRepository
import com.vidsave.downloader.data.local.VidSaveDatabase
import com.vidsave.downloader.data.network.MediaResolver

class VidSaveApplication : Application() {
    val database by lazy { VidSaveDatabase.getInstance(this) }
    val downloadRepository by lazy { DownloadRepository(this, database.downloadDao()) }
    val settingsRepository by lazy { SettingsRepository(this) }
    val mediaResolver by lazy { MediaResolver() }
}
